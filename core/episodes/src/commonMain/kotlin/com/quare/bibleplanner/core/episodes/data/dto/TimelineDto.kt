package com.quare.bibleplanner.core.episodes.data.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class TimelineDto(
    @SerialName("episode") val episode: TimelineEpisodeDto,
    @SerialName("speakers") val speakers: Map<String, String>,
    @SerialName("lines") val lines: List<TimelineLineDto>,
    @SerialName("cues") val cues: List<TimelineCueDto>,
    @SerialName("scenes") val scenes: List<TimelineSceneDto>,
    // Why: each element is decoded on its own, so a type this app doesn't know yet is skipped instead of failing the episode.
    @SerialName("elements") val elements: List<JsonObject>,
    @SerialName("media") val media: TimelineMediaDto?,
    /*
     * Why: absent from files published before parts existed; read as any JSON so a "parts" that isn't a list only loses
     * the parts, and each part is decoded on its own, so a broken one is skipped instead of failing the episode.
     */
    @SerialName("parts") val parts: JsonElement?,
)
