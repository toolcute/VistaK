package dev.ragnarok.fenrir.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.BitmapDrawable
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import com.squareup.picasso3.Transformation
import dev.ragnarok.fenrir.R
import dev.ragnarok.fenrir.media.music.MusicPlaybackController
import dev.ragnarok.fenrir.media.music.PlayerStatus
import dev.ragnarok.fenrir.nonNullNoEmpty
import dev.ragnarok.fenrir.picasso.PicassoInstance.Companion.with
import dev.ragnarok.fenrir.picasso.transforms.PolyTransformation
import dev.ragnarok.fenrir.picasso.transforms.RoundTransformation
import dev.ragnarok.fenrir.place.PlaceFactory
import dev.ragnarok.fenrir.settings.Settings
import dev.ragnarok.fenrir.toColor
import dev.ragnarok.fenrir.util.Utils
import dev.ragnarok.fenrir.util.coroutines.CancelableJob
import dev.ragnarok.fenrir.util.coroutines.CoroutinesUtils.delayTaskFlow
import dev.ragnarok.fenrir.util.coroutines.CoroutinesUtils.sharedFlowToMain
import dev.ragnarok.fenrir.util.coroutines.CoroutinesUtils.toMain

/**
 * Compact Material 3 now-playing card: album cover with a progress ring, track/artist text and
 * large back / play-pause / forward controls. Playback behaviour is unchanged.
 */
class MiniPlayerView : FrameLayout, CustomSeekBar.CustomSeekBarListener {
    private var mPlayerDisposable = CancelableJob()
    private var mAccountDisposable = CancelableJob()
    private var mRefreshDisposable = CancelableJob()
    private var mAccountId = 0L
    private lateinit var visual: ImageView
    private lateinit var playCover: ImageView
    private lateinit var title: TextView
    private lateinit var subtitle: TextView
    private lateinit var progressRing: VistaCoverProgressView
    private lateinit var playButton: ImageButton
    private lateinit var card: MaterialCardView
    private lateinit var mProgress: CustomSeekBar
    private lateinit var root: View

    constructor(context: Context) : super(context) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?) : super(context, attrs) {
        init()
    }

    constructor(context: Context, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context, attrs, defStyleAttr
    ) {
        init()
    }

    private fun init() {
        if (isInEditMode) return
        root = LayoutInflater.from(context).inflate(R.layout.mini_player, this)
        card = root.findViewById(R.id.mini_player_card)
        val play = root.findViewById<View>(R.id.item_audio_play)
        playCover = root.findViewById(R.id.item_audio_play_cover)
        visual = root.findViewById(R.id.item_audio_visual)
        visual.setImageResource(R.drawable.ic_play_mini)
        progressRing = root.findViewById(R.id.cover_progress_ring)
        title = root.findViewById(R.id.mini_title)
        subtitle = root.findViewById(R.id.mini_subtitle)
        playButton = root.findViewById(R.id.mini_play)
        playButton.setImageResource(R.drawable.ic_play_mini)
        root.visibility = if (MusicPlaybackController.miniPlayerVisibility) VISIBLE else GONE

        val openPlayer = {
            PlaceFactory.getPlayerPlace(mAccountId).tryOpenWith(context)
            Unit
        }
        card.setOnClickListener { openPlayer() }
        card.setOnLongClickListener {
            MusicPlaybackController.closeMiniPlayer()
            root.visibility = GONE
            true
        }

        root.findViewById<View>(R.id.open_player).setOnClickListener { openPlayer() }
        root.findViewById<View>(R.id.close_player).setOnClickListener {
            MusicPlaybackController.closeMiniPlayer()
            root.visibility = GONE
        }
        root.findViewById<View>(R.id.close_player).setOnLongClickListener {
            MusicPlaybackController.stop()
            true
        }

        play.setOnClickListener { togglePlayback() }
        play.setOnLongClickListener {
            MusicPlaybackController.next()
            true
        }
        playButton.setOnClickListener { togglePlayback() }
        root.findViewById<View>(R.id.mini_prev).setOnClickListener {
            MusicPlaybackController.previous()
        }
        root.findViewById<View>(R.id.mini_next).setOnClickListener {
            MusicPlaybackController.next()
        }

        mProgress = root.findViewById(R.id.seek_player_pos)
        mProgress.setCustomSeekBarListener(this)
    }

    private fun togglePlayback() {
        try {
            MusicPlaybackController.playOrPause()
            updatePlaybackControls()
        } catch (_: Exception) {
        }
    }

    private fun queueNextRefresh() {
        mRefreshDisposable.cancel()
        mRefreshDisposable.set(
            delayTaskFlow(500)
                .toMain {
                    refreshCurrentTime()
                    queueNextRefresh()
                }
        )
    }

    private val transformCover: Transformation
        get() = if (Settings.get().main().isAudio_round_icon) {
            RoundTransformation()
        } else {
            PolyTransformation()
        }

    @get:DrawableRes
    private val audioCoverSimple: Int
        get() = if (Settings.get().main().isAudio_round_icon) {
            R.drawable.audio_button
        } else {
            R.drawable.audio_button_material
        }

    private fun updatePlaybackControls() {
        try {
            val playing = MusicPlaybackController.isPlaying
            visual.setImageResource(
                if (playing) R.drawable.ic_pause_mini else R.drawable.ic_play_mini
            )
            playButton.setImageResource(
                if (playing) R.drawable.ic_pause_mini else R.drawable.ic_play_mini
            )
            if (playing) {
                playCover.setColorFilter("#33000000".toColor())
            } else {
                playCover.clearColorFilter()
            }
        } catch (_: Exception) {
        }
    }

    private fun updateNowPlayingInfo() {
        val artist = MusicPlaybackController.artistName
        val trackName = MusicPlaybackController.trackName
        title.text = Utils.firstNonEmptyString(trackName, " ")
        subtitle.text = Utils.firstNonEmptyString(artist, " ")
        val audio = MusicPlaybackController.currentAudio
        val placeholder = AppCompatResources.getDrawable(context, audioCoverSimple)
        if (audio != null && placeholder != null && audio.thumb_image_little.nonNullNoEmpty()) {
            with()
                .load(audio.thumb_image_little)
                .placeholder(placeholder)
                .transform(transformCover)
                .into(playCover)
        } else {
            with().cancelRequest(playCover)
            playCover.setImageResource(audioCoverSimple)
        }
        playCover.post { applyCoverTint() }
    }

    /** Blends the album art's dominant color into the card surface for a dynamic M3 tone. */
    private fun applyCoverTint() {
        try {
            val bitmap: Bitmap? = (playCover.drawable as? BitmapDrawable)?.bitmap
            val surface = MaterialColors.getColor(
                context,
                com.google.android.material.R.attr.colorSurfaceContainerHigh,
                Color.DKGRAY
            )
            val dominant = if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                val buckets = HashMap<Int, Int>()
                val stepX = (bitmap.width / 10).coerceAtLeast(1)
                val stepY = (bitmap.height / 10).coerceAtLeast(1)
                var y = 0
                while (y < bitmap.height) {
                    var x = 0
                    while (x < bitmap.width) {
                        val c = bitmap.getPixel(x, y)
                        val key = (c and 0xE0E0E0) or 0xFF000000.toInt()
                        buckets[key] = (buckets[key] ?: 0) + 1
                        x += stepX
                    }
                    y += stepY
                }
                buckets.maxByOrNull { it.value }?.key ?: surface
            } else {
                surface
            }
            card.setCardBackgroundColor(ColorUtils.blendARGB(surface, dominant, 0.22f))
        } catch (_: Exception) {
        }
    }

    private fun updateVisibility() {
        root.visibility = if (MusicPlaybackController.miniPlayerVisibility) VISIBLE else GONE
    }

    private fun resolveControlViews() {
        val preparing = MusicPlaybackController.isPreparing
        val initialized = MusicPlaybackController.isInitialized
        mProgress.isEnabled = !preparing && initialized
        playButton.isEnabled = initialized
    }

    @SuppressLint("SetTextI18n")
    private fun refreshCurrentTime() {
        if (!MusicPlaybackController.isInitialized) {
            mProgress.updateFullState(-1, -1, -1)
            progressRing.setProgress(0f)
            return
        }
        try {
            val pos = MusicPlaybackController.position()
            val duration = MusicPlaybackController.duration()
            if (pos >= 0 && duration > 0) {
                mProgress.updateFullState(duration, pos, MusicPlaybackController.bufferPosition())
                progressRing.setProgress(pos.toFloat() / duration.toFloat())
            } else {
                mProgress.updateFullState(-1, -1, -1)
                progressRing.setProgress(0f)
            }
        } catch (_: Exception) {
        }
    }

    private fun receiveFullAudioInfo() {
        try {
            updateVisibility()
            updateNowPlayingInfo()
            updatePlaybackControls()
            resolveControlViews()
            refreshCurrentTime()
        } catch (_: Exception) {
        }
    }

    private fun onServiceBindEvent(@PlayerStatus status: Int) {
        when (status) {
            PlayerStatus.UPDATE_METADATA -> receiveFullAudioInfo()
            PlayerStatus.UPDATE_PLAY_PAUSE -> {
                updateVisibility()
                updatePlaybackControls()
                resolveControlViews()
            }

            PlayerStatus.SERVICE_KILLED -> receiveFullAudioInfo()
            PlayerStatus.REPEAT_MODE_CHANGED, PlayerStatus.SHUFFLE_MODE_CHANGED,
            PlayerStatus.UPDATE_PLAY_LIST, PlayerStatus.UPDATE_TRACK_INFO -> Unit
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isInEditMode) return
        receiveFullAudioInfo()
        mAccountId = Settings.get().accounts().current
        mAccountDisposable.set(
            Settings.get().accounts().observeChanges.sharedFlowToMain { mAccountId = it })
        queueNextRefresh()
        mPlayerDisposable.set(
            MusicPlaybackController.observeServiceBinding()
                .sharedFlowToMain { onServiceBindEvent(it) })
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (isInEditMode) return
        mPlayerDisposable.cancel()
        mAccountDisposable.cancel()
        mRefreshDisposable.cancel()
    }

    override fun onSeekBarDrag(position: Long) {
        MusicPlaybackController.seek(position)
    }

    override fun onSeekBarMoving(position: Long) = Unit
}
