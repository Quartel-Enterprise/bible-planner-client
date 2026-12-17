package com.quare.bibleplanner.feature.episodes.presentation.helper

import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerCorner
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerDragModel
import com.quare.bibleplanner.feature.episodes.presentation.model.EpisodeMiniPlayerPlacement
import kotlin.test.Test
import kotlin.test.assertEquals

internal class EpisodeMiniPlayerPlacementResolverTest {
    private val resolver = EpisodeMiniPlayerPlacementResolver()

    @Test
    fun `GIVEN a video let go still in each quarter of the room WHEN resolving THEN rests in the nearest corner`() {
        // Given
        val drags = mapOf(
            EpisodeMiniPlayerCorner.TOP_START to drag(
                centerX = 100f,
                centerY = 200f,
            ),
            EpisodeMiniPlayerCorner.TOP_END to drag(
                centerX = 300f,
                centerY = 200f,
            ),
            EpisodeMiniPlayerCorner.BOTTOM_START to drag(
                centerX = 100f,
                centerY = 600f,
            ),
            EpisodeMiniPlayerCorner.BOTTOM_END to drag(
                centerX = 300f,
                centerY = 600f,
            ),
        )

        // When
        val placements = drags.mapValues { (_, drag) -> resolver.resolve(drag) }

        // Then
        assertEquals(
            drags.keys.associateWith(::undocked),
            placements,
        )
    }

    @Test
    fun `GIVEN a video at the bottom end flung up to the start WHEN resolving THEN rests in the top start`() {
        // Given
        val drag = drag(
            centerX = 300f,
            centerY = 600f,
            velocityX = -800f,
            velocityY = -2_000f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.TOP_START), placement)
    }

    @Test
    fun `GIVEN a video just past the middle drifting back WHEN resolving THEN rests where it was heading`() {
        // Given
        val drag = drag(
            centerX = 210f,
            centerY = 600f,
            velocityX = -100f,
            velocityY = 0f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.BOTTOM_START), placement)
    }

    @Test
    fun `GIVEN a video at the bottom flung past the left edge WHEN resolving THEN docks at the bottom start`() {
        // Given
        val drag = drag(
            centerX = 60f,
            centerY = 600f,
            velocityX = -1_000f,
            velocityY = 0f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.BOTTOM_START), placement)
    }

    @Test
    fun `GIVEN a video at the top flung past the right edge WHEN resolving THEN docks at the top end`() {
        // Given
        val drag = drag(
            centerX = 340f,
            centerY = 200f,
            velocityX = 1_000f,
            velocityY = 0f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.TOP_END), placement)
    }

    @Test
    fun `GIVEN a video dragged so that more than a third of it is out of the left WHEN resolving THEN docks there`() {
        // Given
        val drag = drag(
            centerX = 15f,
            centerY = 200f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.TOP_START), placement)
    }

    @Test
    fun `GIVEN a video dragged so that more than a third of it is out of the right WHEN resolving THEN docks there`() {
        // Given
        val drag = drag(
            centerX = 385f,
            centerY = 600f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.BOTTOM_END), placement)
    }

    @Test
    fun `GIVEN a video dragged just onto the left edge WHEN resolving THEN rests in the corner without docking`() {
        // Given
        val drag = drag(
            centerX = VIDEO_WIDTH / 2,
            centerY = 600f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.BOTTOM_START), placement)
    }

    @Test
    fun `GIVEN a video a quarter out of the right edge WHEN resolving THEN rests in the corner without docking`() {
        // Given
        val drag = drag(
            centerX = AREA_WIDTH - VIDEO_WIDTH / 4,
            centerY = 200f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.TOP_END), placement)
    }

    @Test
    fun `GIVEN a right-to-left language WHEN resolving a video in each quarter THEN the left side is the end`() {
        // Given
        val drags = mapOf(
            EpisodeMiniPlayerCorner.TOP_END to drag(
                centerX = 100f,
                centerY = 200f,
                isRightToLeft = true,
            ),
            EpisodeMiniPlayerCorner.TOP_START to drag(
                centerX = 300f,
                centerY = 200f,
                isRightToLeft = true,
            ),
            EpisodeMiniPlayerCorner.BOTTOM_END to drag(
                centerX = 100f,
                centerY = 600f,
                isRightToLeft = true,
            ),
            EpisodeMiniPlayerCorner.BOTTOM_START to drag(
                centerX = 300f,
                centerY = 600f,
                isRightToLeft = true,
            ),
        )

        // When
        val placements = drags.mapValues { (_, drag) -> resolver.resolve(drag) }

        // Then
        assertEquals(
            drags.keys.associateWith(::undocked),
            placements,
        )
    }

    @Test
    fun `GIVEN a right-to-left language WHEN a video is flung past the left edge THEN docks at the end`() {
        // Given
        val drag = drag(
            centerX = 60f,
            centerY = 600f,
            velocityX = -1_000f,
            velocityY = 0f,
            isRightToLeft = true,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.BOTTOM_END), placement)
    }

    @Test
    fun `GIVEN a tab docked at the left WHEN dragged a little inward THEN stays docked`() {
        // Given
        val drag = drag(
            centerX = 0f + VIDEO_WIDTH / 12,
            centerY = 600f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.BOTTOM_START), placement)
    }

    @Test
    fun `GIVEN a tab docked at the left WHEN dragged inward past a sixth of the video THEN undocks to its corner`() {
        // Given
        val drag = drag(
            centerX = 0f + VIDEO_WIDTH / 4,
            centerY = 600f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.BOTTOM_START), placement)
    }

    @Test
    fun `GIVEN a tab docked at the right WHEN dragged a little inward THEN stays docked`() {
        // Given
        val drag = drag(
            centerX = AREA_WIDTH - VIDEO_WIDTH / 12,
            centerY = 200f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.TOP_END), placement)
    }

    @Test
    fun `GIVEN a tab docked at the right WHEN dragged inward past a sixth of the video THEN undocks to its corner`() {
        // Given
        val drag = drag(
            centerX = AREA_WIDTH - VIDEO_WIDTH / 4,
            centerY = 200f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(undocked(EpisodeMiniPlayerCorner.TOP_END), placement)
    }

    @Test
    fun `GIVEN a tab docked at the left WHEN dragged up to the top half THEN stays docked at the top start`() {
        // Given
        val drag = drag(
            centerX = 0f,
            centerY = 200f,
        )

        // When
        val placement = resolver.resolve(drag)

        // Then
        assertEquals(docked(EpisodeMiniPlayerCorner.TOP_START), placement)
    }

    private fun drag(
        centerX: Float,
        centerY: Float,
        velocityX: Float = 0f,
        velocityY: Float = 0f,
        isRightToLeft: Boolean = false,
    ): EpisodeMiniPlayerDragModel = EpisodeMiniPlayerDragModel(
        centerX = centerX,
        centerY = centerY,
        velocityX = velocityX,
        velocityY = velocityY,
        areaWidth = AREA_WIDTH,
        areaHeight = AREA_HEIGHT,
        videoWidth = VIDEO_WIDTH,
        isRightToLeft = isRightToLeft,
    )

    private fun undocked(corner: EpisodeMiniPlayerCorner): EpisodeMiniPlayerPlacement = EpisodeMiniPlayerPlacement(
        corner = corner,
        isDocked = false,
    )

    private fun docked(corner: EpisodeMiniPlayerCorner): EpisodeMiniPlayerPlacement = EpisodeMiniPlayerPlacement(
        corner = corner,
        isDocked = true,
    )

    private companion object {
        const val AREA_WIDTH = 400f
        const val AREA_HEIGHT = 800f
        const val VIDEO_WIDTH = 120f
    }
}
