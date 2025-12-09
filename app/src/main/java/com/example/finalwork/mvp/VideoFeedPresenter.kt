package com.example.finalwork.mvp

import android.content.Context
import android.util.Log
import kotlinx.coroutines.*

class VideoFeedPresenter(private val context: Context) : VideoFeedContract.Presenter {

    private var view: VideoFeedContract.View? = null
    private val model = VideoModel(context)
    private val scope = MainScope() // 自动使用 Main + SupervisorJob
    private val loadMetrics = mutableListOf<LoadMetric>()
    private var testStartTime = System.currentTimeMillis()
    private var currentVideos: List<com.example.finalwork.VideoItem> = emptyList()

    companion object {
        private const val TAG = "VideoPresenter"
    }

    data class LoadMetric(
        val position: Int,
        val loadTimeMs: Long,
        val isCached: Boolean,
        val timestamp: Long
    ) {
        fun description() = "视频#$position: $loadTimeMs ms (${if (isCached) "缓存" else "网络"})"
    }

    override fun attachView(view: VideoFeedContract.View) {
        this.view = view
        Log.d(TAG, "View 已绑定")
    }

    override fun detachView() {
        view = null
        Log.d(TAG, "View 已解绑")
    }

    override fun setPreloadEnabled(enabled: Boolean) {
        model.enablePreload = enabled
        view?.showTestMode(enabled)
        Log.d(TAG, "预加载功能: ${if (enabled) "已启用" else "已禁用"} | 测试开始时间: $testStartTime")
    }

    override fun loadInitialVideos() {
        scope.launch {
            try {
                val videos = withContext(Dispatchers.IO) { model.loadInitialVideos() }
                currentVideos = videos
                view?.showVideos(videos)
                Log.d(TAG, "初始视频列表已加载: ${videos.size} 个")
            } catch (e: Exception) {
                Log.e(TAG, "加载初始视频失败", e)
            }
        }
    }

    override fun loadMoreVideos() {
        scope.launch {
            try {
                delay(500) // 防抖
                val moreVideos = withContext(Dispatchers.IO) { model.loadMoreVideos() }
                if (moreVideos.isNotEmpty()) {
                    currentVideos += moreVideos
                    view?.appendVideos(moreVideos)
                    Log.d(TAG, "追加视频: ${moreVideos.size} 个")
                }
            } catch (e: Exception) {
                Log.e(TAG, "加载更多视频失败", e)
            }
        }
    }

    override fun onVideoScrolled(position: Int) {
        Log.d(TAG, "准备播放视频 #$position")
        view?.playVideo(position)
        if (currentVideos.isNotEmpty()) {
            model.preloadNextVideos(position, currentVideos.size, currentVideos)
        }
    }

    override fun onVideoLoaded(position: Int, loadTimeMs: Long, isCached: Boolean) {
        loadMetrics.add(LoadMetric(position, loadTimeMs, isCached, System.currentTimeMillis()))
        Log.d(TAG, "✓ 视频 #$position 加载完成 | $loadTimeMs ms | ${if (isCached) "缓存" else "网络"}")
        printStatistics()
    }

    override fun onPause() {
        view?.pauseVideo()
        Log.d(TAG, "视频已暂停")
    }

    override fun onDestroy() {
        Log.d(TAG, "🔴 onDestroy 开始执行 | loadMetrics=${loadMetrics.size}")
        view?.showPerformanceReport(generatePerformanceReport())
        model.cleanup()
        scope.cancel()
        view = null
        Log.d(TAG, "✅ Presenter 资源已释放")
    }

    private fun printStatistics() {
        if (loadMetrics.isEmpty()) return
        val totalCount = loadMetrics.size
        val avgLoad = loadMetrics.map { it.loadTimeMs }.average()
        val cacheHitRate = loadMetrics.count { it.isCached } / totalCount.toFloat() * 100

        Log.d(TAG, "====== 性能统计 ======")
        Log.d(TAG, "播放次数: $totalCount | 平均加载: ${avgLoad.toInt()}ms | 缓存命中率: ${"%.1f".format(cacheHitRate)}%")
    }

    private fun generatePerformanceReport(): String {
        if (loadMetrics.isEmpty()) return "暂无数据"
        val total = loadMetrics.size
        val avgLoad = loadMetrics.map { it.loadTimeMs }.average().toInt()
        val minLoad = loadMetrics.minOf { it.loadTimeMs }
        val maxLoad = loadMetrics.maxOf { it.loadTimeMs }
        val cacheHit = loadMetrics.count { it.isCached }
        val cacheMiss = total - cacheHit
        val duration = (System.currentTimeMillis() - testStartTime) / 1000

        val sb = StringBuilder()
        sb.appendLine("========================================")
        sb.appendLine("           性能测试报告 (MVP架构)")
        sb.appendLine("========================================")
        sb.appendLine("预加载: ${if (model.enablePreload) "✓ 已启用" else "✗ 已禁用"}")
        sb.appendLine("测试时长: ${duration}秒")
        sb.appendLine("----------------------------------------")
        sb.appendLine("播放统计: 总播放=$total | 平均=$avgLoad ms | 最快=$minLoad ms | 最慢=$maxLoad ms")
        sb.appendLine("缓存统计: 命中=$cacheHit | 未命中=$cacheMiss")
        sb.appendLine("----------------------------------------")
        sb.appendLine("详细数据:")
        loadMetrics.forEach { sb.appendLine("  ${it.description()}") }
        sb.appendLine("========================================")
        return sb.toString()
    }
}
