package com.quare.bibleplanner.android.feature.donation

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

internal object DonationIcons {
    val OnChain: ImageVector
        @Composable
        get() = ImageVector
            .Builder(
                name = "OnChain",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(21f, 16.5f)
                curveTo(
                    x1 = 21f,
                    y1 = 16.88f,
                    x2 = 20.79f,
                    y2 = 17.21f,
                    x3 = 20.47f,
                    y3 = 17.38f,
                )
                lineTo(12.57f, 21.82f)
                curveTo(
                    x1 = 12.41f,
                    y1 = 21.94f,
                    x2 = 12.21f,
                    y2 = 22f,
                    x3 = 12f,
                    y3 = 22f,
                )
                curveTo(
                    x1 = 11.79f,
                    y1 = 22f,
                    x2 = 11.59f,
                    y2 = 21.94f,
                    x3 = 11.43f,
                    y3 = 21.82f,
                )
                lineTo(3.53f, 17.38f)
                curveTo(
                    x1 = 3.21f,
                    y1 = 17.21f,
                    x2 = 3f,
                    y2 = 16.88f,
                    x3 = 3f,
                    y3 = 16.5f,
                )
                verticalLineTo(7.5f)
                curveTo(
                    x1 = 3f,
                    y1 = 7.12f,
                    x2 = 3.21f,
                    y2 = 6.79f,
                    x3 = 3.53f,
                    y3 = 6.62f,
                )
                lineTo(11.43f, 2.18f)
                curveTo(
                    x1 = 11.59f,
                    y1 = 2.06f,
                    x2 = 11.79f,
                    y2 = 2f,
                    x3 = 12f,
                    y3 = 2f,
                )
                curveTo(
                    x1 = 12.21f,
                    y1 = 2f,
                    x2 = 12.41f,
                    y2 = 2.06f,
                    x3 = 12.57f,
                    y3 = 2.18f,
                )
                lineTo(20.47f, 6.62f)
                curveTo(
                    x1 = 20.79f,
                    y1 = 6.79f,
                    x2 = 21f,
                    y2 = 7.12f,
                    x3 = 21f,
                    y3 = 7.5f,
                )
                verticalLineTo(16.5f)
                close()
                moveTo(12f, 4.15f)
                lineTo(6.04f, 7.5f)
                lineTo(12f, 10.85f)
                lineTo(17.96f, 7.5f)
                lineTo(12f, 4.15f)
                close()
                moveTo(5f, 15.91f)
                lineTo(11f, 19.29f)
                verticalLineTo(12.58f)
                lineTo(5f, 9.21f)
                verticalLineTo(15.91f)
                close()
                moveTo(19f, 15.91f)
                verticalLineTo(9.21f)
                lineTo(13f, 12.58f)
                verticalLineTo(19.29f)
                lineTo(19f, 15.91f)
                close()
            }.build()

    val LightningBolt: ImageVector
        @Composable
        get() = ImageVector
            .Builder(
                name = "LightningBolt",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(7f, 2f)
                verticalLineTo(13f)
                horizontalLineTo(10f)
                verticalLineTo(22f)
                lineTo(17f, 10f)
                horizontalLineTo(13f)
                lineTo(17f, 2f)
                horizontalLineTo(7f)
                close()
            }.build()

    val Tron: ImageVector
        @Composable
        get() = ImageVector
            .Builder(
                name = "Tron",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(12f, 2f)
                lineTo(4.5f, 20.29f)
                lineTo(5.21f, 21f)
                lineTo(12f, 18f)
                lineTo(18.79f, 21f)
                lineTo(19.5f, 20.29f)
                lineTo(12f, 2f)
                close()
            }.build()

    val Ethereum: ImageVector
        @Composable
        get() = ImageVector
            .Builder(
                name = "Ethereum",
                defaultWidth = 24.dp,
                defaultHeight = 24.dp,
                viewportWidth = 24f,
                viewportHeight = 24f,
            ).path(
                fill = SolidColor(Color.White),
                pathFillType = PathFillType.NonZero,
            ) {
                moveTo(12f, 2f)
                lineTo(4.5f, 14.5f)
                lineTo(12f, 18f)
                lineTo(19.5f, 14.5f)
                lineTo(12f, 2f)
                close()
                moveTo(12f, 22f)
                lineTo(4.5f, 15.5f)
                lineTo(12f, 19f)
                lineTo(19.5f, 15.5f)
                lineTo(12f, 22f)
                close()
            }.build()
}
