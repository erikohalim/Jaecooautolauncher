package com.eriko.carlinkitlauncher

import android.app.Notification
import android.content.Intent
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

class LauncherNotificationService : NotificationListenerService() {

    companion object {
        const val ACTION_UPDATE = "com.eriko.carlinkitlauncher.UPDATE"
        const val EXTRA_TYPE = "type"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val pkg = sbn.packageName
        val extras = sbn.notification.extras ?: return

        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        when (pkg) {
            "com.google.android.apps.maps" -> {
                if (title.isNotBlank() || text.isNotBlank()) {
                    sendUpdate("nav", title, text)
                }
            }
            "com.google.android.apps.youtube.music", "com.spotify.music" -> {
                if (title.isNotBlank()) {
                    sendUpdate("media", title, text)
                }
            }
        }
    }

    private fun sendUpdate(type: String, title: String, text: String) {
        val intent = Intent(ACTION_UPDATE).apply {
            setPackage(packageName)
            putExtra(EXTRA_TYPE, type)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_TEXT, text)
        }
        sendBroadcast(intent)
    }
}
