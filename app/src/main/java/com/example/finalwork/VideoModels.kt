package com.example.finalwork

data class VideoItem(
    val id: String,
    val title: String,
    val authorName: String,
    val avatarUrl: String?,
    val videoUrl: String,
    var likeCount: Int,
    val commentCount: Int,
    var collectCount: Int,
    val shareCount: Int,
    var isLiked: Boolean = false,      // 是否点赞
    var isCollected: Boolean = false   // 是否收藏
)

class VideoRepository {
    private val masterVideoList = listOf(
        VideoItem("1", "Bunny", "作者 1", null, "https://cesium.com/public/SandcastleSampleData/big-buck-bunny_trailer.mp4", 98, 8, 15, 1),
        VideoItem("2", "News 1", "作者 2", null, "https://stream7.iqilu.com/10339/upload_transcode/202002/09/20200209105011F0zPoYzHry.mp4", 305, 30, 40, 15),
        VideoItem("3", "News 2", "作者 3", null, "https://stream7.iqilu.com/10339/upload_transcode/202002/09/20200209104902N3v5Vpxuvb.mp4", 410, 45, 50, 20),
        VideoItem("4", "Bear", "作者 4", null, "https://www.w3schools.com/html/movie.mp4", 250, 22, 33, 11),
        VideoItem("5", "Popular", "作者 5", null, "https://sf1-cdn-tos.huoshanstatic.com/obj/media-fe/xgplayer_doc_video/mp4/xgplayer-demo-360p.mp4", 180, 18, 28, 9),
        VideoItem("6", "Big Rabit", "作者 6", null, "https://www.w3school.com.cn/example/html5/mov_bbb.mp4", 500, 50, 60, 25),
        VideoItem("7", "Time", "作者 7", null, "http://devimages.apple.com/iphone/samples/bipbop/bipbopall.m3u8", 333, 33, 44, 12)
    )
    private var page = 0

    fun loadInitial(): List<VideoItem> {
        page = 0
        return generatePage(page)
    }

    fun loadMore(): List<VideoItem> {
        page++
        return generatePage(page)
    }

    private fun generatePage(page: Int): List<VideoItem> {

        val itemsPerPage = 5 // 每次加载5个
        val items = mutableListOf<VideoItem>()
        val startIndex = page * itemsPerPage

        for (i in 0 until itemsPerPage) {
            // 使用取模运算(%)来循环从 masterVideoList 中获取视频
            val indexInMasterList = (startIndex + i) % masterVideoList.size
            val originalItem = masterVideoList[indexInMasterList]

            // 创建一个带有唯一ID的新对象，以帮助RecyclerView正确处理列表更新
            items.add(originalItem.copy(id = "instance_${startIndex + i}"))
        }
        return items
    }
}

