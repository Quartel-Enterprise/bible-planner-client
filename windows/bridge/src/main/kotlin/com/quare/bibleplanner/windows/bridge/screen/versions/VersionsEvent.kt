package com.quare.bibleplanner.windows.bridge.screen.versions

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface VersionsEvent {
    @Serializable
    @SerialName("select")
    data class Select(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("download")
    data class Download(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("pause")
    data class Pause(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("resume")
    data class Resume(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("update")
    data class Update(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("delete")
    data class Delete(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("search")
    data class Search(
        val query: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("selectSuggestion")
    data class SelectSuggestion(
        val id: String,
    ) : VersionsEvent

    @Serializable
    @SerialName("openFilters")
    data object OpenFilters : VersionsEvent

    @Serializable
    @SerialName("dismissFilters")
    data object DismissFilters : VersionsEvent

    @Serializable
    @SerialName("toggleFilter")
    data class ToggleFilter(
        val language: String?,
    ) : VersionsEvent

    @Serializable
    @SerialName("clearFilters")
    data object ClearFilters : VersionsEvent

    @Serializable
    @SerialName("setSync")
    data class SetSync(
        val isOn: Boolean,
    ) : VersionsEvent

    @Serializable
    @SerialName("retry")
    data object Retry : VersionsEvent

    @Serializable
    @SerialName("back")
    data object Back : VersionsEvent
}
