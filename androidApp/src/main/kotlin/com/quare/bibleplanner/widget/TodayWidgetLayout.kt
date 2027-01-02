package com.quare.bibleplanner.widget

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.quare.bibleplanner.MainActivity
import com.quare.bibleplanner.R
import com.quare.bibleplanner.core.todayreading.domain.model.TodayReadingState

private val touchTarget = 48.dp
private val markCircleSize = 40.dp

@Composable
internal fun TodayWidgetLayout(content: TodayWidgetContent) {
    val context = LocalContext.current
    val size = TodayWidgetSize.entries.first { size -> size.minSize == LocalSize.current }
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .withRoundedBackground(
                color = GlanceTheme.colors.secondaryContainer,
                radiusRes = R.dimen.today_widget_corner,
                shapeRes = R.drawable.today_widget_card_shape,
            ).clickable(
                actionStartActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        .withTodayWidgetClick(
                            state = content.state,
                            day = content.dayToRead,
                        ),
                ),
            ),
    ) {
        when (size) {
            TodayWidgetSize.STRIP -> StripLayout(content)
            TodayWidgetSize.SQUARE -> SquareLayout(content)
            TodayWidgetSize.WIDE -> WideLayout(content)
            TodayWidgetSize.LARGE -> LargeLayout(content)
        }
    }
}

@Composable
private fun StripLayout(content: TodayWidgetContent) {
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(
            start = 16.dp,
            end = 8.dp,
        ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            TitleText(content)
            HeadlineText(
                content = content,
                fontSize = 16.sp,
                maxLines = 1,
            )
        }
        MarkAsReadIcon(content)
    }
}

@Composable
private fun SquareLayout(content: TodayWidgetContent) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(
            start = 16.dp,
            top = 14.dp,
            end = 8.dp,
            bottom = 8.dp,
        ),
    ) {
        TitleText(content)
        Spacer(modifier = GlanceModifier.height(2.dp))
        HeadlineText(
            content = content,
            fontSize = 18.sp,
            maxLines = 2,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        if (content.hasBottomRow()) {
            Row(
                modifier = GlanceModifier.fillMaxWidth().height(touchTarget),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DetailText(
                    content = content,
                    modifier = GlanceModifier.defaultWeight(),
                )
                MarkAsReadIcon(content)
            }
        }
    }
}

@Composable
private fun WideLayout(content: TodayWidgetContent) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(
            start = 20.dp,
            top = 14.dp,
            end = 16.dp,
            bottom = 8.dp,
        ),
    ) {
        TitleText(content)
        Spacer(modifier = GlanceModifier.height(2.dp))
        HeadlineText(
            content = content,
            fontSize = 20.sp,
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        DetailAndMarkRow(content)
    }
}

@Composable
private fun LargeLayout(content: TodayWidgetContent) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(
            start = 20.dp,
            top = 18.dp,
            end = 16.dp,
            bottom = 12.dp,
        ),
    ) {
        TitleText(content)
        Spacer(modifier = GlanceModifier.height(4.dp))
        HeadlineText(
            content = content,
            fontSize = 24.sp,
            maxLines = 2,
        )
        Spacer(modifier = GlanceModifier.defaultWeight())
        LinearProgressIndicator(
            progress = content.progress,
            modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
            color = GlanceTheme.colors.primary,
            backgroundColor = GlanceTheme.colors.surface,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        SmallText(text = content.progressText)
        DetailAndMarkRow(content)
    }
}

@Composable
private fun DetailAndMarkRow(content: TodayWidgetContent) {
    if (!content.hasBottomRow()) return
    Row(
        modifier = GlanceModifier.fillMaxWidth().height(touchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DetailText(
            content = content,
            modifier = GlanceModifier.defaultWeight(),
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        MarkAsReadPill(content)
    }
}

@Composable
private fun TitleText(content: TodayWidgetContent) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (content.state.isReadDone()) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_check),
                contentDescription = null,
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onSecondaryContainer),
            )
            Spacer(modifier = GlanceModifier.width(4.dp))
        }
        SmallText(
            text = content.title,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun HeadlineText(
    content: TodayWidgetContent,
    fontSize: TextUnit,
    maxLines: Int,
) {
    Text(
        text = content.headline,
        maxLines = maxLines,
        style = TextStyle(
            color = GlanceTheme.colors.onSecondaryContainer,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
        ),
    )
}

@Composable
private fun DetailText(
    content: TodayWidgetContent,
    modifier: GlanceModifier,
) {
    Box(modifier = modifier) { SmallText(text = content.detail) }
}

@Composable
private fun SmallText(
    text: String,
    fontWeight: FontWeight = FontWeight.Normal,
) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(
            color = GlanceTheme.colors.onSecondaryContainer,
            fontSize = 13.sp,
            fontWeight = fontWeight,
        ),
    )
}

// Why: the circle is smaller than the area that takes the tap, which Android wants 48 dp wide.
@Composable
private fun MarkAsReadIcon(content: TodayWidgetContent) {
    val day = content.dayToRead ?: return
    Box(
        modifier = GlanceModifier.size(touchTarget).clickable(day.toMarkAsReadAction()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .size(markCircleSize)
                .withRoundedBackground(
                    color = GlanceTheme.colors.primary,
                    radiusRes = R.dimen.today_widget_button_corner,
                    shapeRes = R.drawable.today_widget_button_shape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(R.drawable.ic_widget_check),
                contentDescription = content.markAsReadText,
                modifier = GlanceModifier.size(22.dp),
                colorFilter = ColorFilter.tint(GlanceTheme.colors.onPrimary),
            )
        }
    }
}

@Composable
private fun MarkAsReadPill(content: TodayWidgetContent) {
    val day = content.dayToRead ?: return
    Box(
        modifier = GlanceModifier.height(touchTarget).clickable(day.toMarkAsReadAction()),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = GlanceModifier
                .height(markCircleSize)
                .withRoundedBackground(
                    color = GlanceTheme.colors.primary,
                    radiusRes = R.dimen.today_widget_button_corner,
                    shapeRes = R.drawable.today_widget_button_shape,
                ).padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = content.markAsReadText,
                maxLines = 1,
                style = TextStyle(
                    color = GlanceTheme.colors.onPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}

// Why: a finished plan has no next day to name nor one to mark.
private fun TodayWidgetContent.hasBottomRow(): Boolean = detail.isNotEmpty() || dayToRead != null

private fun TodayReadingState.isReadDone(): Boolean =
    this == TodayReadingState.UP_TO_DATE || this == TodayReadingState.PLAN_DONE
