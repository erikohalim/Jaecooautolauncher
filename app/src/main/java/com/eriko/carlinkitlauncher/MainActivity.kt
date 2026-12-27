package com.eriko.carlinkitlauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var audioManager: AudioManager
    private lateinit var bannerNav: LinearLayout
    private lateinit var tvNavTitle: TextView
    private lateinit var tvNavText: TextView
    private lateinit var tvMediaTitle: TextView
    private lateinit var tvMediaSubtitle: TextView
    private lateinit var panelAudio: LinearLayout
    private lateinit var youtubeWebView: WebView
    private var ytLoaded = false

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val type = intent.getStringExtra(LauncherNotificationService.EXTRA_TYPE)
            val title = intent.getStringExtra(LauncherNotificationService.EXTRA_TITLE).orEmpty()
            val text = intent.getStringExtra(LauncherNotificationService.EXTRA_TEXT).orEmpty()

            if (type == "nav") {
                bannerNav.visibility = View.VISIBLE
                tvNavTitle.text = title
                tvNavText.text = text
            } else if (type == "media") {
                tvMediaTitle.text = title
                tvMediaSubtitle.text = text
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        bannerNav = findViewById(R.id.bannerNav)
        tvNavTitle = findViewById(R.id.tvNavTitle)
        tvNavText = findViewById(R.id.tvNavText)
        tvMediaTitle = findViewById(R.id.tvMediaTitle)
        tvMediaSubtitle = findViewById(R.id.tvMediaSubtitle)
        panelAudio = findViewById(R.id.panelAudio)
        youtubeWebView = findViewById(R.id.youtubeWebView)

        val mapWebView = findViewById<WebView>(R.id.mapWebView)
        mapWebView.settings.javaScriptEnabled = true
        mapWebView.settings.domStorageEnabled = true
        mapWebView.webViewClient = WebViewClient()
        mapWebView.loadUrl("https://www.openstreetmap.org/#map=13/-6.0025/106.0111")

        youtubeWebView.settings.javaScriptEnabled = true
        youtubeWebView.settings.domStorageEnabled = true
        youtubeWebView.settings.mediaPlaybackRequiresUserGesture = false
        youtubeWebView.webViewClient = WebViewClient()
        youtubeWebView.webChromeClient = WebChromeClient()

        // Tombol buka izin Notification Listener (wajib diaktifkan 1x di Carlinkit)
        findViewById<Button>(R.id.btnPermNotif).setOnClickListener {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }

        findViewById<Button>(R.id.btnOpenMapsApp).setOnClickListener {
            showDestinationDialog()
        }
        findViewById<Button>(R.id.dockMaps).setOnClickListener {
            launchApp("com.google.android.apps.maps", "Google Maps")
        }
        findViewById<Button>(R.id.dockAudio).setOnClickListener {
            youtubeWebView.visibility = View.GONE
            panelAudio.visibility = View.VISIBLE
        }
        findViewById<Button>(R.id.dockYouTube).setOnClickListener {
            panelAudio.visibility = View.GONE
            youtubeWebView.visibility = View.VISIBLE
            if (!ytLoaded) {
                youtubeWebView.loadUrl("https://m.youtube.com")
                ytLoaded = true
            }
        }
        findViewById<Button>(R.id.dockApps).setOnClickListener {
            showAppDrawer()
        }
        findViewById<Button>(R.id.btnCarHome).setOnClickListener {
            moveTaskToBack(true)
        }

        findViewById<Button>(R.id.btnPrev).setOnClickListener {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
        }
        findViewById<Button>(R.id.btnPlayPause).setOnClickListener {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        }
        findViewById<Button>(R.id.btnNext).setOnClickListener {
            sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        }
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(LauncherNotificationService.ACTION_UPDATE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(updateReceiver, filter)
        }
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(updateReceiver)
    }

    private fun sendMediaKey(keyCode: Int) {
        val t = System.currentTimeMillis()
        audioManager.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, keyCode, 0))
        audioManager.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, keyCode, 0))
    }

    private fun showDestinationDialog() {
        val input = EditText(this)
        input.hint = "Contoh: Summarecon Mall Serpong"

        AlertDialog.Builder(this)
            .setTitle("Mau ke mana?")
            .setView(input)
            .setPositiveButton("Mulai Navigasi") { _, _ ->
                val dest = input.text.toString().trim()
                if (dest.isNotEmpty()) {
                    val uri = Uri.parse("google.navigation:q=${Uri.encode(dest)}")
                    val intent = Intent(Intent.ACTION_VIEW, uri).setPackage("com.google.android.apps.maps")
                    try {
                        startActivity(intent)
                    } catch (e: Exception) {
                        launchApp("com.google.android.apps.maps", "Google Maps")
                    }
                } else {
                    launchApp("com.google.android.apps.maps", "Google Maps")
                }
            }
            .setNegativeButton("Buka Peta Saja") { _, _ ->
                launchApp("com.google.android.apps.maps", "Google Maps")
            }
            .show()
    }

    private fun launchApp(packageName: String, label: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "$label belum terpasang", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showAppDrawer() {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
            .sortedBy { it.loadLabel(packageManager).toString() }
        val labels = apps.map { it.loadLabel(packageManager).toString() }
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)

        AlertDialog.Builder(this)
            .setTitle("Aplikasi Carlinkit")
            .setAdapter(adapter) { _, which ->
                launchApp(apps[which].activityInfo.packageName, labels[which])
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}
