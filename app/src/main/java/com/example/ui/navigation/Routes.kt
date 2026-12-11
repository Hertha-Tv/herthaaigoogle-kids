package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed interface HerthaRoute {
    @Serializable
    data object Home : HerthaRoute

    @Serializable
    data object LiveTv : HerthaRoute

    @Serializable
    data object HerthaMatchcenter : HerthaRoute

    @Serializable
    data object MediaLibrary : HerthaRoute

    @Serializable
    data object Movies : HerthaRoute

    @Serializable
    data object Series : HerthaRoute

    @Serializable
    data object RecordingsMultiview : HerthaRoute

    @Serializable
    data object Settings : HerthaRoute

    @Serializable
    data object Search : HerthaRoute

    @Serializable
    data class Player(
        val channelId: Long = -1L,
        val directUrl: String = "",
        val title: String = ""
    ) : HerthaRoute

    @Serializable
    data class YouTubePlayer(
        val videoId: String,
        val title: String,
        val channelName: String
    ) : HerthaRoute
}
