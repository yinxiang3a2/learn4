package com.example.finalwork

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.PagerSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.example.finalwork.mvp.VideoFeedContract
import com.example.finalwork.mvp.VideoFeedMvpAdapter
import com.example.finalwork.mvp.VideoFeedPresenter
import com.example.finalwork.VideoItem
import com.google.android.material.bottomsheet.BottomSheetDialog


class MainActivity : AppCompatActivity(), VideoFeedContract.View {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: VideoFeedMvpAdapter
    private lateinit var presenter: VideoFeedPresenter

    companion object {
        private const val TAG = "MainActivity"
        // ⚠️ 测试开关：改为 false 测试"优化前"，改为 true 测试"优化后"
        private const val ENABLE_PRELOAD = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        supportActionBar?.hide()

        // 🆕 测试时清除缓存（可选）
         clearCacheForTest()

        // 初始化 Presenter
        presenter = VideoFeedPresenter(this)
        presenter.attachView(this)
        presenter.setPreloadEnabled(ENABLE_PRELOAD)

        // 设置 RecyclerView
        setupRecyclerView()

        // 加载初始数据
        presenter.loadInitialVideos()
    }

    /**
     * 🆕 清除缓存用于测试
     * 在测试前取消注释 onCreate 中的调用
     */
    private fun clearCacheForTest() {
        try {
            CacheUtil.releaseCache()
            val cacheDir = java.io.File(cacheDir, "media")
            if (cacheDir.exists()) {
                cacheDir.deleteRecursively()
                Log.d(TAG, "✓ 缓存已清除")
            }
        } catch (e: Exception) {
            Log.e(TAG, "清除缓存失败: ${e.message}")
        }
    }

    /**
     * 设置 RecyclerView
     */
    private fun setupRecyclerView() {
        recyclerView = findViewById(R.id.rv_videos)
        val layoutManager = LinearLayoutManager(this, RecyclerView.VERTICAL, false)
        recyclerView.layoutManager = layoutManager

        val snapHelper = PagerSnapHelper()
        snapHelper.attachToRecyclerView(recyclerView)

        // ❌ 原本写成 val adapter → 局部变量
        // ❌ 改成直接赋值给类属性 adapter
        adapter = VideoFeedMvpAdapter(
            context = this,
            onVideoLoadComplete = { position: Int, loadTimeMs: Long, isCached: Boolean ->
                Log.d(TAG, "视频 #$position 加载完成, 耗时: $loadTimeMs ms, 已缓存: $isCached")
            },
            onVideoInteract = {
                    position: Int,
                    videoItem: VideoItem,
                    type: VideoFeedMvpAdapter.InteractType,
                    isSelected: Boolean
                ->

                when (type) {
                    VideoFeedMvpAdapter.InteractType.LIKE -> {
                        // 点赞逻辑
                    }
                    VideoFeedMvpAdapter.InteractType.COLLECT -> {
                        // 收藏逻辑
                    }
                    VideoFeedMvpAdapter.InteractType.COMMENT -> {
                        openCommentDialog(videoItem)
                    }
                }
            }
        )


        recyclerView.adapter = adapter

        recyclerView.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
                super.onScrollStateChanged(recyclerView, newState)
                if (newState == RecyclerView.SCROLL_STATE_IDLE) {
                    val position = getCurrentVisiblePosition()
                    if (position != RecyclerView.NO_POSITION) {
                        presenter.onVideoScrolled(position)
                    }
                }
                if (!recyclerView.canScrollVertically(1)) {
                    presenter.loadMoreVideos()
                }
            }
        })

        recyclerView.post {
            val position = getCurrentVisiblePosition()
            if (position != RecyclerView.NO_POSITION) {
                presenter.onVideoScrolled(position)
            }
        }
    }


    /**
     * 获取当前可见的视频位置
     */
    private fun getCurrentVisiblePosition(): Int {
        val layoutManager = recyclerView.layoutManager as? LinearLayoutManager ?: return RecyclerView.NO_POSITION
        return layoutManager.findFirstCompletelyVisibleItemPosition()
            .takeIf { it != RecyclerView.NO_POSITION }
            ?: layoutManager.findFirstVisibleItemPosition()
    }

    // =========================
    // View 接口实现
    // =========================

    override fun showVideos(videos: List<VideoItem>) {
        adapter.submitList(videos)
        Log.d(TAG, "显示视频列表: ${videos.size} 个")
    }

    override fun appendVideos(videos: List<VideoItem>) {
        val currentList = adapter.currentList.toMutableList()
        currentList.addAll(videos)
        adapter.submitList(currentList)
        Log.d(TAG, "追加视频: ${videos.size} 个")
    }

    override fun playVideo(position: Int) {
        adapter.playVideoAt(position, recyclerView)
    }
    private fun openCommentDialog(videoItem: VideoItem) {
        val dialog = BottomSheetDialog(this)
        val view = layoutInflater.inflate(R.layout.dialog_comment, null)
        dialog.setContentView(view)
        dialog.show()
    }


    override fun pauseVideo() {
        adapter.pauseCurrent()
    }

    override fun showTestMode(isPreloadEnabled: Boolean) {
        val testMode = if (isPreloadEnabled) "启用预加载" else "禁用预加载"
        Toast.makeText(this, "测试模式: $testMode (MVP架构)", Toast.LENGTH_LONG).show()
        Log.i(TAG, "========================================")
        Log.i(TAG, "应用启动 - 测试模式: $testMode")
        Log.i(TAG, "架构: MVP")
        Log.i(TAG, "========================================")
    }

    override fun showPerformanceReport(report: String) {
        Log.i(TAG, "\n$report")
    }

    // =========================
    // 生命周期管理
    // =========================

    override fun onPause() {
        super.onPause()
        presenter.onPause()
    }

    override fun onDestroy() {
        super.onDestroy()
        presenter.onDestroy()
        adapter.release()
        CacheUtil.releaseCache()
    }
}
