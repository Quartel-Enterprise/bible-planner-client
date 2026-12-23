package com.quare.bibleplanner.wear.glance.complication

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.MonochromaticImage
import androidx.wear.watchface.complications.data.MonochromaticImageComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import com.quare.bibleplanner.core.watch.presentation.glance.WatchGlancePresenter
import com.quare.bibleplanner.wear.R
import com.quare.bibleplanner.wear.WearActivity
import org.koin.android.ext.android.inject

class TodayComplicationService : SuspendingComplicationDataSourceService() {
    private val presenter: WatchGlancePresenter by inject()

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        scheduleMidnightComplicationUpdate()
        return createData(
            type = request.complicationType,
            content = presenter.loadUiState().toComplicationContentOrNull(resources),
        )
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? = createData(
        type = type,
        content = TodayComplicationContent(
            shortText = PREVIEW_DAY.toString(),
            longText = getString(R.string.wear_day_title, PREVIEW_DAY),
        ),
    )

    private fun createData(
        type: ComplicationType,
        content: TodayComplicationContent?,
    ): ComplicationData? {
        val description = (content?.longText ?: getString(R.string.wear_connect_account)).toComplicationText()
        return when (type) {
            ComplicationType.SHORT_TEXT ->
                ShortTextComplicationData
                    .Builder(
                        text = content?.shortText.orEmpty().toComplicationText(),
                        contentDescription = description,
                    ).setMonochromaticImage(createIcon())
                    .setTapAction(createOpenAppIntent())
                    .build()

            ComplicationType.LONG_TEXT ->
                LongTextComplicationData
                    .Builder(
                        text = content?.longText.orEmpty().toComplicationText(),
                        contentDescription = description,
                    ).setMonochromaticImage(createIcon())
                    .setTapAction(createOpenAppIntent())
                    .build()

            ComplicationType.MONOCHROMATIC_IMAGE ->
                MonochromaticImageComplicationData
                    .Builder(
                        monochromaticImage = createIcon(),
                        contentDescription = description,
                    ).setTapAction(createOpenAppIntent())
                    .build()

            else -> null
        }
    }

    private fun createIcon(): MonochromaticImage = MonochromaticImage
        .Builder(Icon.createWithResource(this, R.drawable.ic_complication))
        .build()

    private fun createOpenAppIntent(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, WearActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun String.toComplicationText(): ComplicationText = PlainComplicationText.Builder(this).build()

    private companion object {
        const val PREVIEW_DAY = 87
    }
}
