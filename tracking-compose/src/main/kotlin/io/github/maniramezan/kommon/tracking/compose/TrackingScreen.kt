package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.maniramezan.kommon.tracking.ExposureLedger
import io.github.maniramezan.kommon.tracking.ExposurePolicy
import io.github.maniramezan.kommon.tracking.TrackingID
import io.github.maniramezan.kommon.tracking.TrackingScope
import io.github.maniramezan.kommon.tracking.TrackingValue

/**
 * Starts an independent appearance. Configuration changes retain its ledger. Leaving composition for
 * any other reason ends the appearance, even when the host retains values for a screen it may show
 * again (a back stack, a tab). Pausing or backgrounding cancels any in-progress dwell without clearing
 * exposures already recorded.
 */
@Composable
@Suppress("ktlint:standard:function-naming")
public fun TrackingScreen(
    id: TrackingID,
    exposurePaused: Boolean = false,
    policy: ExposurePolicy = ExposurePolicy.Default,
    content: @Composable () -> Unit,
) {
    val logger = LocalTrackingLogger.current
    val scope = remember(id.value, logger) { TrackingScope(id, logger) }
    val ledger = retain(id.value) { ExposureLedger() }
    val isChangingConfiguration by rememberUpdatedState(LocalConfigurationChange.current)
    DisposableEffect(ledger) {
        onDispose { if (!isChangingConfiguration()) ledger.reset() }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var resumed by remember(lifecycle) { mutableStateOf(lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }
    DisposableEffect(lifecycle) {
        val observer =
            LifecycleEventObserver { _, _ ->
                resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            }
        lifecycle.addObserver(observer)
        resumed = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose { lifecycle.removeObserver(observer) }
    }
    val context =
        ExposureContext(ledger, policy, resumed && !exposurePaused) {
            lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
    CompositionLocalProvider(LocalTrackingScope provides scope, LocalExposureContext provides context, content = content)
}

/** Provides a child scope without adding any layout or tracking exposure automatically. */
@Composable
@Suppress("ktlint:standard:function-naming")
public fun TrackingContainer(
    id: TrackingID,
    position: Int? = null,
    attributes: Map<String, TrackingValue> = emptyMap(),
    content: @Composable () -> Unit,
) {
    val parent = LocalTrackingScope.current
    val scope = remember(parent, id.value, position, attributes) { parent?.container(id, position, attributes) }
    CompositionLocalProvider(LocalTrackingScope provides scope, content = content)
}
