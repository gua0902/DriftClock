package com.antigravity.driftclock.media

import android.app.Notification
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MusicNotificationListener : NotificationListenerService(),
    MediaSessionManager.OnActiveSessionsChangedListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val listenerComponent by lazy {
        ComponentName(this, MusicNotificationListener::class.java)
    }
    private var sessionManager: MediaSessionManager? = null
    private var listeningForSessions = false
    private var currentController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishCurrentController()
            if (state?.state == PlaybackState.STATE_STOPPED ||
                state?.state == PlaybackState.STATE_ERROR
            ) {
                refreshActiveSessions()
            }
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishCurrentController()
        }

        override fun onSessionDestroyed() {
            attachController(null)
            refreshActiveSessions()
        }
    }

    override fun onCreate() {
        super.onCreate()
        sessionManager = getSystemService(MediaSessionManager::class.java)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            sessionManager?.addOnActiveSessionsChangedListener(
                this,
                listenerComponent,
                mainHandler,
            )
            listeningForSessions = true
            refreshActiveSessions()
        } catch (error: SecurityException) {
            Log.w("DriftClockMedia", "Notification access is not active", error)
            MediaStateRepository.clear()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not subscribe to media sessions", error)
            MediaStateRepository.clear()
        }
    }

    override fun onListenerDisconnected() {
        stopListening()
        attachController(null)
        MediaStateRepository.clear()
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        stopListening()
        attachController(null)
        MediaStateRepository.clear()
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (!sbn.notification.hasMediaSession()) return
        mainHandler.post { refreshActiveSessions() }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (sbn.packageName != currentController?.packageName) return
        mainHandler.post { publishCurrentController() }
    }

    override fun onActiveSessionsChanged(controllers: MutableList<MediaController>?) {
        val next = controllers.orEmpty().maxWithOrNull(
            compareBy<MediaController> { playbackPriority(it.playbackState) }
                .thenBy { it.playbackState?.lastPositionUpdateTime ?: 0L },
        )
        attachController(next)
        publishCurrentController()
    }

    private fun refreshActiveSessions() {
        try {
            val sessions = sessionManager?.getActiveSessions(listenerComponent)
            onActiveSessionsChanged(sessions)
        } catch (error: SecurityException) {
            Log.w("DriftClockMedia", "Cannot read active media sessions", error)
            attachController(null)
            MediaStateRepository.clear()
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Media session refresh failed", error)
        }
    }

    private fun stopListening() {
        if (!listeningForSessions) return
        try {
            sessionManager?.removeOnActiveSessionsChangedListener(this)
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not remove session listener", error)
        }
        listeningForSessions = false
    }

    private fun attachController(next: MediaController?) {
        val previous = currentController
        if (previous?.sessionToken == next?.sessionToken) return

        if (previous != null) {
            try {
                previous.unregisterCallback(controllerCallback)
            } catch (error: RuntimeException) {
                Log.w("DriftClockMedia", "Could not unregister old media callback", error)
            }
        }
        currentController = next
        if (next != null) {
            try {
                next.registerCallback(controllerCallback, mainHandler)
            } catch (error: RuntimeException) {
                Log.w("DriftClockMedia", "Could not register media callback", error)
                currentController = null
            }
        }
        if (next == null) MediaStateRepository.clear()
    }

    private fun publishCurrentController() {
        val controller = currentController ?: run {
            MediaStateRepository.clear()
            return
        }
        try {
            val playback = controller.playbackState
            val metadata = controller.metadata
            val mediaNotification = findMediaNotification(controller)
            val artwork = notificationArtwork(mediaNotification)
                ?: metadataArtwork(metadata)
            val title = metadata?.getText(MediaMetadata.METADATA_KEY_TITLE)?.toString()
                ?: mediaNotification?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            val artist = metadata?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()
                ?: metadata?.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.toString()
                ?: mediaNotification?.extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString()

            MediaStateRepository.publish(
                MediaUiState(
                    isAvailable = true,
                    isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
                    title = title?.takeIf { it.isNotBlank() },
                    artist = artist?.takeIf { it.isNotBlank() },
                    artwork = artwork,
                ),
                controller.transportControls,
            )
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not publish media state", error)
        }
    }

    private fun findMediaNotification(controller: MediaController): Notification? {
        return try {
            val mediaNotifications = activeNotifications.filter {
                it.notification.hasMediaSession()
            }
            mediaNotifications.firstOrNull {
                it.notification.mediaSessionToken() == controller.sessionToken
            }?.notification ?: mediaNotifications.firstOrNull {
                it.packageName == controller.packageName
            }?.notification
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not inspect media notifications", error)
            null
        }
    }

    @Suppress("DEPRECATION")
    private fun notificationArtwork(notification: Notification?): Bitmap? {
        notification ?: return null
        try {
            val drawable = notification.getLargeIcon()?.loadDrawable(this)
            drawableToBitmap(drawable)?.let { return it }
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not load notification artwork", error)
        }
        return notificationBitmap(notification, Notification.EXTRA_LARGE_ICON)
            ?: notificationBitmap(notification, Notification.EXTRA_LARGE_ICON_BIG)
    }

    @Suppress("DEPRECATION")
    private fun notificationBitmap(notification: Notification, key: String): Bitmap? =
        try {
            notification.extras.getParcelable<Bitmap>(key)
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Unexpected notification artwork format", error)
            null
        }

    private fun metadataArtwork(metadata: MediaMetadata?): Bitmap? {
        metadata ?: return null
        for (key in ARTWORK_METADATA_KEYS) {
            try {
                metadata.getBitmap(key)?.let { return it }
            } catch (error: RuntimeException) {
                Log.w("DriftClockMedia", "Unexpected media artwork format", error)
            }
        }
        return null
    }

    private fun drawableToBitmap(drawable: Drawable?): Bitmap? {
        drawable ?: return null
        if (drawable is BitmapDrawable) return drawable.bitmap
        return try {
            val sourceWidth = drawable.intrinsicWidth.takeIf { it > 0 } ?: FALLBACK_ART_SIZE
            val sourceHeight = drawable.intrinsicHeight.takeIf { it > 0 } ?: FALLBACK_ART_SIZE
            val scale = min(1f, MAX_ART_SIZE.toFloat() / max(sourceWidth, sourceHeight))
            val width = (sourceWidth * scale).roundToInt().coerceAtLeast(1)
            val height = (sourceHeight * scale).roundToInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, width, height)
            drawable.draw(canvas)
            bitmap
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not convert notification artwork", error)
            null
        }
    }

    private companion object {
        const val MAX_ART_SIZE = 512
        const val FALLBACK_ART_SIZE = 256
        val ARTWORK_METADATA_KEYS = arrayOf(
            MediaMetadata.METADATA_KEY_ALBUM_ART,
            MediaMetadata.METADATA_KEY_ART,
            MediaMetadata.METADATA_KEY_DISPLAY_ICON,
        )

        fun playbackPriority(playback: PlaybackState?): Int = when (playback?.state) {
            PlaybackState.STATE_PLAYING -> 4
            PlaybackState.STATE_BUFFERING,
            PlaybackState.STATE_CONNECTING,
            PlaybackState.STATE_FAST_FORWARDING,
            PlaybackState.STATE_REWINDING,
            PlaybackState.STATE_SKIPPING_TO_NEXT,
            PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
            PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM,
            -> 3
            PlaybackState.STATE_PAUSED -> 2
            else -> 0
        }
    }
}

@Suppress("DEPRECATION")
private fun Notification.mediaSessionToken(): MediaSession.Token? = try {
    extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
} catch (_: RuntimeException) {
    null
}

private fun Notification.hasMediaSession(): Boolean =
    extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
