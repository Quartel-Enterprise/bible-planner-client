package com.quare.bibleplanner.windows.bridge.screen.annotations

import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationPeriod
import com.quare.bibleplanner.feature.verse.annotations.presentation.model.AnnotationTypeFilter
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal sealed interface AnnotationsEvent {
    @Serializable
    @SerialName("back")
    data object Back : AnnotationsEvent

    @Serializable
    @SerialName("search")
    data class Search(
        val query: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("selectType")
    data class SelectType(
        val filter: AnnotationTypeFilter,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("selectColor")
    data class SelectColor(
        val colorKey: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("openBooks")
    data object OpenBooks : AnnotationsEvent

    @Serializable
    @SerialName("selectBook")
    data class SelectBook(
        val bookId: String?,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("openPeriods")
    data object OpenPeriods : AnnotationsEvent

    @Serializable
    @SerialName("selectPeriod")
    data class SelectPeriod(
        val period: AnnotationPeriod,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("dismissMenu")
    data object DismissMenu : AnnotationsEvent

    @Serializable
    @SerialName("applyRange")
    data class ApplyRange(
        val start: LocalDate,
        val end: LocalDate?,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("dismissRange")
    data object DismissRange : AnnotationsEvent

    @Serializable
    @SerialName("clearFilters")
    data object ClearFilters : AnnotationsEvent

    @Serializable
    @SerialName("open")
    data class Open(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("openItemMenu")
    data class OpenItemMenu(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("dismissItemMenu")
    data object DismissItemMenu : AnnotationsEvent

    @Serializable
    @SerialName("openInChapter")
    data class OpenInChapter(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("openNote")
    data class OpenNote(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("share")
    data class Share(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("remove")
    data class Remove(
        val key: String,
    ) : AnnotationsEvent

    @Serializable
    @SerialName("confirmRemoval")
    data object ConfirmRemoval : AnnotationsEvent

    @Serializable
    @SerialName("cancelRemoval")
    data object CancelRemoval : AnnotationsEvent

    @Serializable
    @SerialName("useVersion")
    data class UseVersion(
        val id: String,
    ) : AnnotationsEvent
}
