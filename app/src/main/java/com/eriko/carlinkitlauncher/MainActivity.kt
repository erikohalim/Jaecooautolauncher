package com.eriko.carlinkitlauncher

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.transition.TransitionManager
import com.eriko.carlinkitlauncher.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    // State mode tampilan
    private var currentMedia = "ytmusic" // "ytmusic", "spotify", "youtube"
    private var isMapsFullscreen = false
    private var isNavMuted = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        updateNetworkStatus()
        applyLayoutMode()
        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        updateNetworkStatus()
    }

    private fun setupListeners() {
        // Klik Maps di dock bawah = Toggle Fullscreen Maps
        binding.dockMaps.setOnClickListener {
            isMapsFullscreen = !isMapsFullscreen
            applyLayoutMode()
        }

        // Klik tombol Expand di pojok Maps juga = Toggle Fullscreen
        binding.btnExpandMaps.setOnClickListener {
            isMapsFullscreen = !isMapsFullscreen
            applyLayoutMode()
        }

        // Klik area Maps untuk membuka Google Maps
        binding.mapsClickArea.setOnClickListener {
            launchApp("com.google.android.apps.maps", "Google Maps")
        }

        // Toggle Mute Navigasi (Visual State)
        binding.btnMuteNav.setOnClickListener {
            isNavMuted = !isNavMuted
            binding.btnMuteNav.text = if (isNavMuted) "Suara OFF" else "Suara ON"
            binding.btnMuteNav.setTextColor(
                Color.parseColor(if (isNavMuted) "#94A3B8" else "#38BDF8")
            )
        }

        // Switcher Media dari Dock Bawah
        binding.dockYtMusic.setOnClickListener {
            currentMedia = "ytmusic"
            isMapsFullscreen = false
            applyLayoutMode()
        }

        binding.dockSpotify.setOnClickListener {
            currentMedia = "spotify"
            isMapsFullscreen = false
            applyLayoutMode()
        }

        binding.dockYouTube.setOnClickListener {
            currentMedia = "youtube"
            isMapsFullscreen = false
            applyLayoutMode()
        }

        // Tombol Play/Open di Card Media
        binding.btnMediaOpen.setOnClickListener { openCurrentMediaApp() }
        binding.mediaVideoPlaceholder.setOnClickListener { openCurrentMediaApp() }

        // Tombol Apps (App Drawer sederhana berisi semua app ter-install di TBox)
        binding.dockApps.setOnClickListener { showAppDrawer() }

        // Tombol Menu Mobil (Kembali ke sistem head unit OEM)
        binding.btnCarHome.setOnClickListener {
            moveTaskToBack(true)
        }
    }

    private fun applyLayoutMode() {
        TransitionManager.beginDelayedTransition(binding.mainSplitArea)

        val mapsParams = binding.cardMaps.layoutParams as LinearLayout.LayoutParams
        val mediaParams = binding.cardMedia.layoutParams as LinearLayout.LayoutParams

        if (isMapsFullscreen) {
            mapsParams.weight = 100f
            mediaParams.weight = 0f
            binding.cardMedia.visibility = View.GONE
        } else {
            binding.cardMedia.visibility = View.VISIBLE
            if (currentMedia == "youtube") {
                // Mode Video YouTube: Split 50/50
                mapsParams.weight = 50f
                mediaParams.weight = 50f
                binding.mediaVideoPlaceholder.visibility = View.VISIBLE
                binding.tvMediaTitle.text = "YouTube"
                binding.tvMediaSubtitle.text = "Mode Split 50/50 • Layar video lega"
            } else {
                // Mode Audio (YT Music / Spotify): Maps besar ~68%
                mapsParams.weight = 68f
                mediaParams.weight = 32f
                binding.mediaVideoPlaceholder.visibility = View.GONE
                if (currentMedia == "spotify") {
                    binding.tvMediaTitle.text = "Spotify"
                    binding.tvMediaSubtitle.text = "Mode Audio • Ketuk untuk buka Spotify"
                } else {
                    binding.tvMediaTitle.text = "YouTube Music"
                    binding.tvMediaSubtitle.text = "Mode Audio • Ketuk untuk buka YT Music"
                }
            }
        }

        binding.cardMaps.layoutParams = mapsParams
        binding.cardMedia.layoutParams = mediaParams
        updateDockHighlight()
    }

    private fun updateDockHighlight() {
        val activeColor = Color.parseColor("#3B82F6")
        val inactiveColor = Color.parseColor("#94A3B8")

        binding.dockMaps.setTextColor(if (isMapsFullscreen) activeColor else Color.WHITE)
        binding.dockYtMusic.setTextColor(if (!isMapsFullscreen && currentMedia == "ytmusic") activeColor else inactiveColor)
        binding.dockSpotify.setTextColor(if (!isMapsFullscreen && currentMedia == "spotify") activeColor else inactiveColor)
        binding.dockYouTube.setTextColor(if (!isMapsFullscreen && currentMedia == "youtube") activeColor else inactiveColor)
    }

    private fun openCurrentMediaApp() {
        when (currentMedia) {
            "spotify" -> launchApp("com.spotify.music", "Spotify")
            "youtube" -> launchApp("com.google.android.youtube", "YouTube")
            else -> launchApp("com.google.android.apps.youtube.music", "YouTube Music")
        }
    }

    private fun launchApp(packageName: String, label: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent != null) {
            startActivity(intent)
        } else {
            Toast.makeText(this, "$label belum ter-install di TBox", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateNetworkStatus() {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork
        val caps = cm.getNetworkCapabilities(network)
        val connected = caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)

        binding.tvWifiStatus.text = if (connected) "Wi-Fi OK" else "Offline"
        binding.tvWifiStatus.setTextColor(
            Color.parseColor(if (connected) "#38BDF8" else "#EF4444")
        )
    }

    private fun showAppDrawer() {
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps: List<ResolveInfo> = packageManager.queryIntentActivities(intent, 0)
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }

        val labels = apps.map { it.loadLabel(packageManager).toString() }.toTypedArray()
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, labels)

        AlertDialog.Builder(this)
            .setTitle("Aplikasi Carlinkit")
            .setAdapter(adapter) { _, which ->
                val pkg = apps[which].activityInfo.packageName
                launchApp(pkg, labels[which])
            }
            .setNegativeButton("Tutup", null)
            .show()
    }
}
