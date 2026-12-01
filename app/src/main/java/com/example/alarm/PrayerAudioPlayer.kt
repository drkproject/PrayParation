package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.R
import com.example.model.AlarmSoundType

object PrayerAudioPlayer {
    private var mediaPlayer: MediaPlayer? = null

    fun playPreview(context: Context, soundType: AlarmSoundType, onFinished: () -> Unit = {}) {
        stop()
        val rawRes = when (soundType) {
            AlarmSoundType.BEEP -> R.raw.sound_beep
            AlarmSoundType.ADZAN -> R.raw.sound_adzan
        }
        try {
            val uri = Uri.parse("android.resource://${context.packageName}/$rawRes")
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                setOnCompletionListener {
                    it.release()
                    if (mediaPlayer === it) mediaPlayer = null
                    onFinished()
                }
                prepare()
                start()
            }
            mediaPlayer = player
        } catch (_: Exception) {
            onFinished()
        }
    }

    fun stop() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) it.stop()
                it.release()
            }
        } catch (_: Exception) {
        } finally {
            mediaPlayer = null
        }
    }
}
