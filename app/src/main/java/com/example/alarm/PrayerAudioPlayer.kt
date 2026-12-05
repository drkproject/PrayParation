package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.util.Log
import com.example.R
import com.example.model.AlarmSoundType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PreviewAudioOption {
    ADZAN_SUBUH,
    ADZAN_1,
    ADZAN_2,
    BEEP,
}

object PrayerAudioPlayer {
    private const val TAG = "PrayerAudioPlayer"
    private var mediaPlayer: MediaPlayer? = null
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _activeOption = MutableStateFlow<PreviewAudioOption?>(null)
    val activeOption: StateFlow<PreviewAudioOption?> = _activeOption.asStateFlow()

    fun playPreview(
        context: Context,
        option: PreviewAudioOption,
        onFinished: () -> Unit = {},
    ) {
        stop(context)
        val rawRes = when (option) {
            PreviewAudioOption.BEEP -> R.raw.sound_beep
            PreviewAudioOption.ADZAN_1 -> R.raw.sound_adzan
            PreviewAudioOption.ADZAN_2 -> R.raw.sound_adzan_2
            PreviewAudioOption.ADZAN_SUBUH -> R.raw.sound_adzan_subuh
        }
        startPlayback(
            context = context,
            rawRes = rawRes,
            option = option,
            onFinished = onFinished,
        )
    }

    fun playAlarm(
        context: Context,
        soundType: AlarmSoundType,
        isSubuh: Boolean = false,
        onFinished: () -> Unit = {},
    ) {
        stop(context)
        val (rawRes, option) = when {
            soundType == AlarmSoundType.BEEP -> R.raw.sound_beep to PreviewAudioOption.BEEP
            isSubuh || soundType == AlarmSoundType.ADZAN_SUBUH ->
                R.raw.sound_adzan_subuh to PreviewAudioOption.ADZAN_SUBUH
            soundType == AlarmSoundType.ADZAN_2 -> R.raw.sound_adzan_2 to PreviewAudioOption.ADZAN_2
            else -> R.raw.sound_adzan to PreviewAudioOption.ADZAN_1
        }
        startPlayback(
            context = context,
            rawRes = rawRes,
            option = option,
            onFinished = onFinished,
        )
    }

    private fun startPlayback(
        context: Context,
        rawRes: Int,
        option: PreviewAudioOption,
        onFinished: () -> Unit,
    ) {
        val appContext = context.applicationContext
        val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build()

        requestFocus(audioManager, audioAttrs)

        try {
            val afd = appContext.resources.openRawResourceFd(rawRes)
                ?: throw IllegalStateException("Unable to open raw resource $rawRes")

            val player = MediaPlayer().apply {
                setAudioAttributes(audioAttrs)
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setVolume(1.0f, 1.0f)
                setOnPreparedListener { mp ->
                    _activeOption.value = option
                    mp.start()
                }
                setOnCompletionListener { mp ->
                    releasePlayer(mp, audioManager)
                    onFinished()
                }
                setOnErrorListener { mp, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    releasePlayer(mp, audioManager)
                    onFinished()
                    true
                }
                prepareAsync()
            }
            mediaPlayer = player
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play raw resource $rawRes", e)
            abandonFocus(audioManager)
            _activeOption.value = null
            onFinished()
        }
    }

    fun stop(context: Context? = null) {
        val audioManager = context?.applicationContext
            ?.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val current = mediaPlayer
        mediaPlayer = null
        _activeOption.value = null
        if (current != null) {
            try {
                if (current.isPlaying) {
                    current.stop()
                }
                current.reset()
                current.release()
            } catch (_: Exception) {
            }
        }
        abandonFocus(audioManager)
    }

    private fun releasePlayer(mp: MediaPlayer, audioManager: AudioManager?) {
        try {
            mp.reset()
            mp.release()
        } catch (_: Exception) {
        }
        if (mediaPlayer === mp) {
            mediaPlayer = null
            _activeOption.value = null
        }
        abandonFocus(audioManager)
    }

    private fun requestFocus(audioManager: AudioManager?, attrs: AudioAttributes) {
        if (audioManager == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT,
                )
            }
        } catch (_: Exception) {
        }
    }

    private fun abandonFocus(audioManager: AudioManager?) {
        if (audioManager == null) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }
}
