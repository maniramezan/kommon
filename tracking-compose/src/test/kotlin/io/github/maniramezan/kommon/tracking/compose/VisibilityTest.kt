package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.ui.geometry.Rect
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class VisibilityTest {
    private val full = Rect(0f, 0f, 100f, 200f)

    @Test
    fun `visible fraction is the share of the full area`() {
        val cases =
            listOf(
                Triple(full, full, 1f),
                Triple(Rect(0f, 0f, 100f, 100f), full, 0.5f),
                Triple(Rect(50f, 100f, 100f, 200f), full, 0.25f),
                Triple(Rect.Zero, full, 0f),
                Triple(Rect.Zero, Rect.Zero, 0f),
                Triple(Rect(0f, 0f, 100f, 0f), Rect(0f, 0f, 100f, 0f), 0f),
            )
        cases.forEach { (visible, bounds, expected) ->
            assertEquals(expected, visibleFraction(visible, bounds), "visible=$visible full=$bounds")
        }
    }

    @Test
    fun `visibility needs attachment, some area and the minimum fraction`() {
        val cases =
            listOf(
                VisibilityCase(attached = true, fraction = 0.5f, minimum = 0.5f, expected = true),
                VisibilityCase(attached = true, fraction = 0.49f, minimum = 0.5f, expected = false),
                VisibilityCase(attached = false, fraction = 1f, minimum = 0.5f, expected = false),
                VisibilityCase(attached = true, fraction = 0f, minimum = 0f, expected = false),
                VisibilityCase(attached = true, fraction = 0.01f, minimum = 0f, expected = true),
                VisibilityCase(attached = true, fraction = 1f, minimum = 1f, expected = true),
                VisibilityCase(attached = true, fraction = 0.99f, minimum = 1f, expected = false),
            )
        cases.forEach { case ->
            assertEquals(case.expected, isVisible(case.attached, case.fraction, case.minimum), "$case")
        }
    }

    @Test
    fun `exclusive threshold admits exactly the minimum between the end points`() {
        assertEquals(0f, exclusiveThreshold(0f))
        assertEquals(1f, exclusiveThreshold(1f))
        assertTrue(exclusiveThreshold(0.5f) < 0.5f)
        assertEquals(0.5f, exclusiveThreshold(0.5f), absoluteTolerance = 0.0001f)
    }

    private data class VisibilityCase(
        val attached: Boolean,
        val fraction: Float,
        val minimum: Float,
        val expected: Boolean,
    )
}
