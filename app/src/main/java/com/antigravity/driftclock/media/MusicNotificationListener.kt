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
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MusicNotificationListener : NotificationListenerService(),
    MediaSessionManager.OnActiveSessionsChangedListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val artworkExecutor = Executors.newSingleThreadExecutor()
    private val listenerComponent by lazy {
        ComponentName(this, MusicNotificationListener::class.java)
    }
    private var sessionManager: MediaSessionManager? = null
    private var listeningForSessions = false
    private var currentController: MediaController? = null
    private var artworkCacheKey: String? = null
    private var bestArtwork: Bitmap? = null
    private var requestedArtworkKey: String? = null
    private var artworkLoadId = 0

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
        artworkExecutor.shutdownNow()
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
        artworkCacheKey = null
        bestArtwork = null
        requestedArtworkKey = null
        artworkLoadId++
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
            val syncArtwork = buildList {
                addAll(metadataArtworks(metadata))
                notificationArtwork(mediaNotification)?.let(::add)
            }.maxByOrNull { it.width * it.height }?.let(::normalizeArtwork)
            val artworkUris = buildList {
                metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                    ?.takeIf(::isLocalArtworkUri)?.let(::add)
                metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                    ?.takeIf(::isLocalArtworkUri)?.let(::add)
            }.distinct()
            val artKey = buildString {
                append(controller.sessionToken)
                append('|')
                append(metadata?.getString(MediaMetadata.METADATA_KEY_TITLE))
                append('|')
                append(metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM))
                append('|')
                append(artworkUris.joinToString(","))
            }
            if (artworkCacheKey != artKey) {
                artworkCacheKey = artKey
                bestArtwork = null
                requestedArtworkKey = null
                artworkLoadId++
            }
            if (syncArtwork != null &&
                (bestArtwork == null ||
                    syncArtwork.width * syncArtwork.height >
                    bestArtwork!!.width * bestArtwork!!.height)
            ) {
                bestArtwork = syncArtwork
            }
            val artwork = bestArtwork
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
                    artworkWidth = artwork?.width ?: 0,
                    artworkHeight = artwork?.height ?: 0,
                ),
                controller.transportControls,
            )
            requestHighResolutionArtwork(controller, artKey, artworkUris)
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not publish media state", error)
        } catch (error: OutOfMemoryError) {
            Log.w("DriftClockMedia", "Media artwork exhausted memory; clearing state", error)
            bestArtwork = null
            MediaStateRepository.clear()
        }
    }

    private fun requestHighResolutionArtwork(
        controller: MediaController,
        artKey: String,
        uris: List<String>,
    ) {
        if (uris.isEmpty() || requestedArtworkKey == artKey) return
        requestedArtworkKey = artKey
        val requestId = ++artworkLoadId
        val token = controller.sessionToken
        artworkExecutor.execute {
            val loaded = try {
                ArtworkLoader.loadBest(this, uris)
            } catch (error: OutOfMemoryError) {
                Log.w("DriftClockMedia", "Album artwork exhausted memory", error)
                null
            } catch (error: RuntimeException) {
                Log.w("DriftClockMedia", "Album artwork loader failed", error)
                null
            } ?: return@execute
            mainHandler.post {
                if (requestId != artworkLoadId ||
                    currentController?.sessionToken != token ||
                    artworkCacheKey != artKey
                ) {
                    return@post
                }
                val normalized = normalizeArtwork(loaded) ?: return@post
                val previous = bestArtwork
                if (previous == null ||
                    normalized.width * normalized.height > previous.width * previous.height
                ) {
                    bestArtwork = normalized
                }
                MediaStateRepository.updateArtwork(bestArtwork ?: normalized)
            }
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

    private fun metadataArtworks(metadata: MediaMetadata?): List<Bitmap> {
        metadata ?: return emptyList()
        val artworks = mutableListOf<Bitmap>()
        for (key in ARTWORK_METADATA_KEYS) {
            try {
                metadata.getBitmap(key)?.let { artworks += it }
            } catch (error: RuntimeException) {
                Log.w("DriftClockMedia", "Unexpected media artwork format", error)
            }
        }
        return artworks
    }

    private fun normalizeArtwork(bitmap: Bitmap): Bitmap? {
        if (bitmap.width <= MAX_ART_SIZE && bitmap.height <= MAX_ART_SIZE) return bitmap
        return try {
            val scale = min(
                MAX_ART_SIZE.toFloat() / bitmap.width,
                MAX_ART_SIZE.toFloat() / bitmap.height,
            )
            val width = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val height = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } catch (error: OutOfMemoryError) {
            Log.w("DriftClockMedia", "Album artwork was too large to normalize", error)
            null
        } catch (error: RuntimeException) {
            Log.w("DriftClockMedia", "Could not normalize album artwork", error)
            null
        }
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
        const val MAX_ART_SIZE = 1024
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

private fun isLocalArtworkUri(raw: String): Boolean {
    val scheme = Uri.parse(raw).scheme
    return scheme == "content" || scheme == "file"
}

@Suppress("DEPRECATION")
private fun Notification.mediaSessionToken(): MediaSession.Token? = try {
    extras.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
} catch (_: RuntimeException) {
    null
}

private fun Notification.hasMediaSession(): Boolean =
    extras.containsKey(Notification.EXTRA_MEDIA_SESSION)
