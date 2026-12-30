package com.quare.bibleplanner.core.watch.domain.model

enum class WatchScreen(
    val screenName: String,
) {
    CONNECT(screenName = "watch_connect"),
    TODAY(screenName = "watch_today"),
    EPISODES(screenName = "watch_episodes"),
    EPISODE_LIST(screenName = "watch_episode_list"),
    EPISODE_PLAYER(screenName = "watch_episode_player"),
    CHAPTER(screenName = "watch_chapter"),
    DAY(screenName = "watch_day"),
    READER(screenName = "watch_reader"),
    LISTENING(screenName = "watch_listening"),
    BIBLE_VERSION(screenName = "watch_bible_version"),
    DAY_COMPLETE(screenName = "watch_day_complete"),
}
