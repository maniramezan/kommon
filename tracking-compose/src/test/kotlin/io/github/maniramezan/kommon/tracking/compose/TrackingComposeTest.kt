package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.retain.LocalRetainedValuesStoreProvider
import androidx.compose.runtime.retain.ManagedRetainedValuesStore
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.maniramezan.kommon.foundation.KommonLogger
import io.github.maniramezan.kommon.tracking.TrackingEvent
import io.github.maniramezan.kommon.tracking.TrackingID
import io.github.maniramezan.kommon.tracking.TrackingSink
import kotlinx.coroutines.delay
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private data class Id(
    override val value: String,
) : TrackingID

@RunWith(AndroidJUnit4::class)
class TrackingComposeTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `configuration recreation keeps the ledger of a retained screen`() {
        assertEquals(1, exposuresAfterReappearing(retained = true, changingConfiguration = true))
    }

    @Test
    fun `retained screen that reappears counts exposures again`() {
        assertEquals(2, exposuresAfterReappearing(retained = true, changingConfiguration = false))
    }

    @Test
    fun `discarded screen that reappears counts exposures again`() {
        assertEquals(2, exposuresAfterReappearing(retained = false, changingConfiguration = false))
    }

    @Test
    fun `screen with saved state that reappears counts exposures again`() {
        val events = mutableListOf<TrackingEvent>()
        var destination by mutableStateOf("catalog")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            val saved = rememberSaveableStateHolder()
            CompositionLocalProvider(LocalTrackingSink provides TrackingSink { events += it }) {
                saved.SaveableStateProvider(destination) { TrackedScreen(Id(destination)) }
            }
        }
        advance(600)
        change { destination = "detail" }
        advance(600)
        change { destination = "catalog" }
        advance(600)
        assertEquals(listOf("catalog", "detail", "catalog"), events.map { it.element.screen })
    }

    private fun exposuresAfterReappearing(
        retained: Boolean,
        changingConfiguration: Boolean,
    ): Int {
        val store = ManagedRetainedValuesStore()
        val events = mutableListOf<TrackingEvent>()
        var attached by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            if (attached) {
                LocalRetainedValuesStoreProvider(store) {
                    CompositionLocalProvider(
                        LocalTrackingSink provides TrackingSink { events += it },
                        LocalConfigurationChange provides { changingConfiguration },
                    ) {
                        TrackedScreen(Id("catalog"))
                    }
                }
            }
        }
        advance(600)
        assertEquals(1, events.size)
        change {
            if (retained) store.enableRetainingExitedValues() else store.disableRetainingExitedValues()
            attached = false
        }
        advance(32)
        change { attached = true }
        advance(600)
        return events.size
    }

    @Composable
    @Suppress("ktlint:standard:function-naming")
    private fun TrackedScreen(id: Id) {
        TrackingScreen(id) {
            val item = rememberTracker().component(Id("item"))
            Box(Modifier.size(100.dp).trackExposure(item, "one"))
        }
    }

    @Test
    fun `dwell completes at 500 milliseconds but not 499`() {
        val events = mutableListOf<TrackingEvent>()
        var started = -1L
        val dwell: suspend (Long) -> Unit = {
            started = compose.mainClock.currentTime
            delay(it)
        }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalTrackingSink provides TrackingSink { events += it },
                LocalExposureDwell provides dwell,
            ) {
                TrackingScreen(Id("catalog")) {
                    val element = rememberTracker().component(Id("item"))
                    Box(Modifier.size(100.dp).trackExposure(element, "one"))
                }
            }
        }
        advance(50)
        assertTrue(started >= 0)
        val elapsed = compose.mainClock.currentTime - started
        compose.mainClock.advanceTimeBy(499 - elapsed, ignoreFrameDuration = true)
        compose.waitForIdle()
        assertTrue(events.isEmpty())
        compose.mainClock.advanceTimeBy(1, ignoreFrameDuration = true)
        compose.waitForIdle()
        assertEquals(1, events.size)
    }

    @Test
    fun `tap reaches sink once and invalid elements are skipped`() {
        val events = mutableListOf<TrackingEvent>()
        lateinit var tracker: Tracker
        compose.setContent {
            CompositionLocalProvider(LocalTrackingSink provides TrackingSink { events += it }) {
                TrackingScreen(Id("catalog")) {
                    tracker = rememberTracker().container(Id("shelf"), position = 3)
                }
            }
        }
        compose.runOnIdle {
            val item = tracker.component(Id("item"), position = 2)
            tracker.tapped(item)
            tracker.tapped(tracker.component(Id("Bad")))
            assertEquals(listOf<TrackingEvent>(TrackingEvent.Tapped(item)), events)
        }
    }

    @Test
    fun `no sink is safe and container scope is inherited`() {
        lateinit var tracker: Tracker
        compose.setContent {
            TrackingScreen(Id("catalog")) {
                TrackingContainer(Id("shelf"), position = 2) {
                    tracker = rememberTracker()
                }
            }
        }
        compose.runOnIdle {
            assertEquals(listOf("shelf"), tracker.containerElement?.containers)
            assertEquals(2, tracker.containerElement?.containerPosition)
            tracker.tapped(tracker.component(Id("item")))
        }
    }

    @Test
    fun `invalid elements and sink failures are logged without disrupting the caller`() {
        val logger = CapturingLogger()
        lateinit var tracker: Tracker
        compose.setContent {
            CompositionLocalProvider(
                LocalTrackingLogger provides logger,
                LocalTrackingSink provides TrackingSink { error("sink failure") },
            ) {
                TrackingScreen(Id("catalog")) {
                    tracker = rememberTracker()
                }
            }
        }
        compose.runOnIdle {
            tracker.tapped(tracker.component(Id("item")))
            tracker.tapped(tracker.component(Id("Invalid")))
            assertEquals(3, logger.warnings)
        }
    }

    @Test
    fun `movement above the threshold does not restart dwell`() {
        val events = mutableListOf<TrackingEvent>()
        var x by mutableIntStateOf(-50)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalTrackingSink provides TrackingSink { events += it }) {
                TrackingScreen(Id("catalog")) {
                    val element = rememberTracker().component(Id("item"))
                    Box(Modifier.size(100.dp).clipToBounds()) {
                        Box(Modifier.offset(x.dp).size(100.dp).trackExposure(element, "one"))
                    }
                }
            }
        }
        advance(300)
        change { x = -20 }
        advance(300)
        assertEquals(1, events.size)
    }

    @Test
    fun `visibility dwell resets on interruption and deduplicates until next appearance`() {
        val events = mutableListOf<TrackingEvent>()
        var x by mutableIntStateOf(-51)
        var shown by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalTrackingSink provides TrackingSink { events += it }) {
                if (shown) {
                    TrackingScreen(Id("catalog")) {
                        val element = rememberTracker().component(Id("item"))
                        Box(Modifier.size(100.dp).clipToBounds()) {
                            Box(Modifier.offset(x.dp).size(100.dp).trackExposure(element, "one"))
                        }
                    }
                }
            }
        }
        advance(600)
        assertTrue(events.isEmpty())
        change { x = -50 }
        advance(400)
        assertTrue(events.isEmpty())
        change { x = -51 }
        advance(100)
        change { x = -50 }
        advance(400)
        assertTrue(events.isEmpty())
        advance(150)
        assertEquals(1, events.size)
        change { x = -51 }
        advance(50)
        change { x = -50 }
        advance(600)
        assertEquals(1, events.size)
        change { shown = false }
        advance(32)
        change { shown = true }
        advance(600)
        assertEquals(2, events.size)
    }

    @Test
    fun `pause lifecycle and reused identity each restart dwell`() {
        val events = mutableListOf<TrackingEvent>()
        var paused by mutableStateOf(false)
        var identity by mutableStateOf("one")
        val owner = TestOwner()
        owner.lifecycle.currentState = Lifecycle.State.RESUMED
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                LocalTrackingSink provides TrackingSink { events += it },
                LocalLifecycleOwner provides owner,
            ) {
                TrackingScreen(Id("catalog"), exposurePaused = paused) {
                    val element = rememberTracker().component(Id("item"))
                    Box(Modifier.size(100.dp).trackExposure(element, identity))
                }
            }
        }
        advance(300)
        change { paused = true }
        advance(600)
        assertTrue(events.isEmpty())
        change { paused = false }
        advance(300)
        change { owner.lifecycle.currentState = Lifecycle.State.STARTED }
        advance(600)
        assertTrue(events.isEmpty())
        change { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        advance(300)
        change { identity = "two" }
        advance(300)
        assertTrue(events.isEmpty())
        advance(250)
        assertEquals(1, events.size)
        change { identity = "one" }
        advance(550)
        assertEquals(2, events.size)
    }

    private fun advance(milliseconds: Long) {
        compose.mainClock.advanceTimeBy(milliseconds)
        compose.waitForIdle()
    }

    private fun change(action: () -> Unit) {
        compose.runOnIdle(action)
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.waitForIdle()
    }

    private class TestOwner : LifecycleOwner {
        override val lifecycle = LifecycleRegistry(this)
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
