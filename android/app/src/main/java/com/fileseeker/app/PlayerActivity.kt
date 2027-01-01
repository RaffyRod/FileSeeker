package com.fileseeker.app

import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import org.videolan.libvlc.LibVLC
import org.videolan.libvlc.Media
import org.videolan.libvlc.MediaPlayer
import org.videolan.libvlc.util.VLCVideoLayout

class PlayerActivity : AppCompatActivity() {
    private lateinit var libVlc: LibVLC
    private lateinit var player: MediaPlayer
    private lateinit var seek: SeekBar
    private lateinit var toggle: Button
    private var dragging = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        ScreenInsets.apply(
            findViewById(R.id.playerRoot),
            (12 * resources.displayMetrics.density).toInt(),
        )
        val path = intent.getStringExtra(EXTRA_PATH) ?: return finish()
        findViewById<TextView>(R.id.playerTitle).text = File(path).name
        seek = findViewById(R.id.seek)
        toggle = findViewById(R.id.toggle)
        libVlc = LibVLC(this, arrayListOf("--aout=opensles"))
        player = MediaPlayer(libVlc)
        player.attachViews(findViewById<VLCVideoLayout>(R.id.video), null, false, false)
        player.setEventListener { event ->
            if (
                event.type == MediaPlayer.Event.TimeChanged ||
                    event.type == MediaPlayer.Event.LengthChanged
            ) {
                runOnUiThread { syncSeek() }
            }
            if (event.type == MediaPlayer.Event.Playing) runOnUiThread { toggle.text = "Pausa" }
            if (
                event.type == MediaPlayer.Event.Paused || event.type == MediaPlayer.Event.EndReached
            ) {
                runOnUiThread { toggle.text = "Reproducir" }
            }
        }
        val media = Media(libVlc, Uri.fromFile(File(path)))
        player.media = media
        media.release()
        player.play()

        findViewById<Button>(R.id.close).setOnClickListener { finish() }
        toggle.setOnClickListener {
            if (player.isPlaying) player.pause() else player.play()
        }
        seek.setOnSeekBarChangeListener(
            object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) =
                    Unit

                override fun onStartTrackingTouch(bar: SeekBar?) {
                    dragging = true
                }

                override fun onStopTrackingTouch(bar: SeekBar?) {
                    val length = player.length
                    if (length > 0) player.time = length * seek.progress / 1000
                    dragging = false
                }
            },
        )
    }

    private fun syncSeek() {
        val length = player.length
        if (!dragging && length > 0) seek.progress = ((player.time * 1000) / length).toInt()
    }

    override fun onStop() {
        super.onStop()
        player.stop()
    }

    override fun onDestroy() {
        player.detachViews()
        player.release()
        libVlc.release()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_PATH = "path"
    }
}
