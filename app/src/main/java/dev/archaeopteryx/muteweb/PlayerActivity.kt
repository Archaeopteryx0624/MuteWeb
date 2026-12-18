package dev.archaeopteryx.muteweb

import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import java.io.File

class PlayerActivity : AppCompatActivity() {
    private var player: ExoPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val path = intent.getStringExtra("path") ?: return finish()
        val file = File(path)
        if (file.extension.lowercase() in setOf("jpg", "jpeg", "png", "gif", "webp")) {
            setContentView(ImageView(this).apply { setImageURI(Uri.fromFile(file)) })
            return
        }
        // The audio track type is disabled, so no audio output is ever opened.
        val p = ExoPlayer.Builder(this).build()
        p.trackSelectionParameters = p.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
        p.volume = 0f
        val view = PlayerView(this)
        view.player = p
        setContentView(view)
        p.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
        p.prepare()
        p.playWhenReady = true
        player = p
        Toast.makeText(this, "Silent playback (audio disabled)", Toast.LENGTH_SHORT).show()
    }

    override fun onStop() { super.onStop(); player?.pause() }
    override fun onDestroy() { super.onDestroy(); player?.release(); player = null }
}
