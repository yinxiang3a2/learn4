@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.example.finalwork.mvp
import androidx.appcompat.app.AppCompatActivity
import android.view.View
import android.content.Context
import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.finalwork.CacheUtil
import com.example.finalwork.R
import com.example.finalwork.VideoItem
import com.example.finalwork.databinding.ItemVideoBinding
import android.content.Intent

class VideoFeedMvpAdapter(
    private val context: Context,
    private val onVideoLoadComplete: (position: Int, loadTimeMs: Long, isCached: Boolean) -> Unit,
    private val onVideoInteract: (position: Int, videoItem: VideoItem, type: InteractType, isSelected: Boolean) -> Unit
) : ListAdapter<VideoItem, VideoFeedMvpAdapter.VideoViewHolder>(VideoDiffCallback()) {

    enum class InteractType { LIKE, COMMENT, COLLECT }

    private var player: ExoPlayer = ExoPlayer.Builder(context).build()
    private var currentPlayingPosition = RecyclerView.NO_POSITION
    private var currentPlayingHolder: VideoViewHolder? = null

    private val cacheDataSourceFactory = CacheUtil.getCache(context)?.let { simpleCache ->
        androidx.media3.datasource.cache.CacheDataSource.Factory()
            .setCache(simpleCache)
            .setUpstreamDataSourceFactory(androidx.media3.datasource.DefaultDataSource.Factory(context))
            .setFlags(androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VideoViewHolder {
        val binding = ItemVideoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return VideoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: VideoViewHolder, position: Int) {
        val videoItem = getItem(position)
        holder.binding.playerView.player = null

        // 核心修改：互动事件只更新UI，不刷新RecyclerView
        holder.bind(videoItem)

        holder.bindInteractEvents(videoItem) { type, isSelected ->
            onVideoInteract(position, videoItem, type, isSelected)
        }
    }

    override fun onViewRecycled(holder: VideoViewHolder) {
        super.onViewRecycled(holder)
        if (holder == currentPlayingHolder) {
            holder.binding.playerView.player = null
        }
    }

    fun playVideoAt(position: Int, recyclerView: RecyclerView) {
        if (position == RecyclerView.NO_POSITION || position == currentPlayingPosition) return

        currentPlayingHolder?.binding?.playerView?.player = null
        val newHolder = recyclerView.findViewHolderForAdapterPosition(position) as? VideoViewHolder ?: return

        currentPlayingHolder = newHolder
        currentPlayingPosition = position

        newHolder.binding.playerView.player = player
        val videoItem = getItem(position)
        val mediaItem = MediaItem.fromUri(Uri.parse(videoItem.videoUrl))
        player.setMediaItem(mediaItem)
        player.prepare()
        player.playWhenReady = true

        val startTime = System.currentTimeMillis()
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == androidx.media3.common.Player.STATE_READY) {
                    val loadTime = System.currentTimeMillis() - startTime
                    onVideoLoadComplete(position, loadTime, false)
                    player.removeListener(this)
                }
            }
        })
    }

    fun pauseCurrent() {
        player.pause()
    }

    fun release() {
        player.release()
    }

    class VideoViewHolder(val binding: ItemVideoBinding) : RecyclerView.ViewHolder(binding.root) {

        init {
            // 点击视频暂停/播放
            binding.playerView.setOnClickListener {
                val player = binding.playerView.player ?: return@setOnClickListener
                player.playWhenReady = !player.playWhenReady
            }


        }

        fun bind(item: VideoItem) {
            binding.tvAuthor.text = item.authorName
            binding.tvTitle.text = item.title
            binding.tvCommentCount.text = item.commentCount.toString()
            binding.tvShareCount.text = item.shareCount.toString()
            updateLikeUI(item)
            updateCollectUI(item)
        }

        fun bindInteractEvents(videoItem: VideoItem, onInteract: (type: InteractType, isSelected: Boolean) -> Unit) {
            binding.ivLike.setOnClickListener {
                val newState = !videoItem.isLiked
                videoItem.isLiked = newState
                videoItem.likeCount = if (newState) videoItem.likeCount + 1 else videoItem.likeCount - 1
                updateLikeUI(videoItem)
                onInteract(InteractType.LIKE, newState)
            }
            binding.ivCollect.setOnClickListener {
                val newState = !videoItem.isCollected
                videoItem.isCollected = newState
                if (newState) {
                    videoItem.collectCount += 1
                } else {
                    videoItem.collectCount = maxOf(0, videoItem.collectCount - 1)
                }
                updateCollectUI(videoItem)
                onInteract(InteractType.COLLECT, newState)
            }
            binding.ivComment.setOnClickListener {
                onInteract(InteractType.COMMENT, true)
            }
        }

        private fun updateLikeUI(item: VideoItem) {
            binding.ivLike.setImageResource(if (item.isLiked) R.drawable.ic_liked else R.drawable.ic_like)
            binding.tvLikeCount.text = item.likeCount.toString()
        }

        private fun updateCollectUI(item: VideoItem) {
            binding.ivCollect.setImageResource(if (item.isCollected) R.drawable.ic_collected else R.drawable.ic_collect)
            binding.tvCollectCount.text = item.collectCount.toString()
        }
    }
}

class VideoDiffCallback : DiffUtil.ItemCallback<VideoItem>() {
    override fun areItemsTheSame(oldItem: VideoItem, newItem: VideoItem) = oldItem.id == newItem.id
    override fun areContentsTheSame(oldItem: VideoItem, newItem: VideoItem) = oldItem == newItem
}
