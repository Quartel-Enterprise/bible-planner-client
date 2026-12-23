package com.quare.bibleplanner.core.watch.domain.model

enum class WatchScreen(
    val screenName: String,
) {
    CONNECT(screenName = "watch_connect"),
    TODAY(screenName = "watch_today"),
    EPISODES(screenName = "watch_episodes"),
    DAY(screenName = "watch_day"),
    READER(screenName = "watch_reader"),
    LISTENING(screenName = "watch_listening"),
    DAY_COMPLETE(screenName = "watch_day_complete"),
}
