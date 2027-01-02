package com.quare.bibleplanner.widget

import android.os.Build
import androidx.annotation.DimenRes
import androidx.annotation.DrawableRes
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.unit.ColorProvider

// Why: Android only rounds a widget's views from 12 on; before it, the corners come from a picture of the shape.
internal fun GlanceModifier.withRoundedBackground(
    color: ColorProvider,
    @DimenRes radiusRes: Int,
    @DrawableRes shapeRes: Int,
): GlanceModifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    background(color).cornerRadius(radiusRes)
} else {
    background(
        imageProvider = ImageProvider(shapeRes),
        colorFilter = ColorFilter.tint(color),
    )
}
