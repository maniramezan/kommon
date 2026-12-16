package io.github.maniramezan.kommon.tracking

import io.github.maniramezan.kommon.foundation.KommonLogger
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

private data class Id(
    override val value: String,
) : TrackingID

class TrackingTest {
    @Test
    fun `scope inherits data with inner precedence and isolates siblings`() {
        val original = mutableMapOf("group" to TrackingValue.StringValue("outer"))
        val root = TrackingScope(Id("catalog"))
        assertNull(root.containerElement)
        val outer = root.container(Id("shelf"), 2, original)
        original["group"] = TrackingValue.StringValue("changed")
        val nested = outer.container(Id("row"), 4, mapOf("group" to TrackingValue.StringValue("inner")))
        val item = nested.component(Id("item"), 7, mapOf("key" to TrackingValue.IntValue(12)))
        assertEquals(listOf("shelf", "row"), item.containers)
        assertEquals(4, item.containerPosition)
        assertEquals(7, item.position)
        assertEquals(mapOf("group" to TrackingValue.StringValue("inner"), "key" to TrackingValue.IntValue(12)), item.attributes)
        assertEquals(TrackingValue.StringValue("outer"), outer.containerElement?.attributes?.get("group"))
        assertEquals(listOf("shelf"), outer.component(Id("other")).containers)
        assertNull(root.containerElement)
        assertTrue(assertNotNull(nested.containerElement).isValid)
        assertNull(nested.containerElement?.component)
    }

    @Test
    fun `invalid identifiers and fourth container are logged and invalidate descendants`() {
        val logger = CapturingLogger()
        val badScreen = TrackingScope(Id("Bad"), logger)
        assertFalse(badScreen.component(Id("item")).isValid)
        val root = TrackingScope(Id("catalog"), logger)
        assertFalse(root.component(Id("bad-id")).isValid)
        assertFalse(root.container(Id("Bad")).component(Id("item")).isValid)
        val tooDeep =
            root
                .container(Id("one"))
                .container(Id("two"))
                .container(Id("three"))
                .container(Id("four"))
        assertFalse(assertNotNull(tooDeep.containerElement).isValid)
        assertFalse(tooDeep.component(Id("item")).isValid)
        assertEquals(4, logger.warnings)
        assertTrue(TrackingIDRules.isValid("a123_"))
        assertTrue(TrackingIDRules.isValid("a".repeat(24)))
        listOf("", "_a", "1a", "A", "a".repeat(25), "a\n").forEach {
            assertFalse(TrackingIDRules.isValid(it), it)
        }
    }

    @Test
    fun `ledger deduplicates location and identity but ignores mutable attributes and positions`() {
        val scope = TrackingScope(Id("catalog")).container(Id("shelf"), 1)
        val first = scope.component(Id("item"), 1, mapOf("key" to TrackingValue.IntValue(1)))
        val moved = TrackingScope(Id("catalog")).container(Id("shelf"), 2).component(Id("item"), 3)
        val ledger = ExposureLedger()
        assertTrue(ledger.markExposed(first, "one"))
        assertFalse(ledger.markExposed(moved, "one"))
        assertTrue(ledger.markExposed(first, "two"))
        assertTrue(ledger.markExposed(scope.component(Id("other")), "one"))
        ledger.reset()
        assertTrue(ledger.markExposed(first, "one"))
    }

    @Test
    fun `concurrent marks have exactly one winner`() {
        val element = TrackingScope(Id("catalog")).component(Id("item"))
        val ledger = ExposureLedger()
        val executor = Executors.newFixedThreadPool(8)
        val gate = CountDownLatch(1)
        try {
            val tasks =
                List(64) {
                    executor.submit<Boolean> {
                        gate.await()
                        ledger.markExposed(element, "one")
                    }
                }
            gate.countDown()
            assertEquals(1, tasks.count { it.get() })
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun `policy rejects invalid thresholds`() {
        assertEquals(ExposurePolicy(0.5f, 500), ExposurePolicy.Default)
        assertFailsWith<IllegalArgumentException> { ExposurePolicy(-0.1f) }
        assertFailsWith<IllegalArgumentException> { ExposurePolicy(Float.NaN) }
        assertFailsWith<IllegalArgumentException> { ExposurePolicy(1.1f) }
        assertFailsWith<IllegalArgumentException> { ExposurePolicy(minDurationMs = -1) }
    }

    private class CapturingLogger : KommonLogger {
        var warnings = 0

        override fun debug(
            tag: String,
            message: String,
        ) = Unit

        override fun info(
            tag: String,
            message: String,
        ) = Unit

        override fun warning(
            tag: String,
            message: String,
            error: Throwable?,
        ) {
            warnings++
        }

        override fun error(
            tag: String,
            message: String,
            error: Throwable?,
        ) = Unit
    }
}
