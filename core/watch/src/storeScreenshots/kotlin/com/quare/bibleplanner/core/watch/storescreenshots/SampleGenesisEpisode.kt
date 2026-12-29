package com.quare.bibleplanner.core.watch.storescreenshots

// Why: an episode's length beside its titles, so a row can't take another episode's.
internal class SampleGenesisEpisode(
    val seconds: Int,
    private val english: String,
    private val portuguese: String,
    private val spanish: String,
) {
    fun getTitle(tag: String): String = when (tag) {
        "en-US" -> english
        "pt-BR" -> portuguese
        "es" -> spanish
        else -> error("No sample title in $tag")
    }
}
