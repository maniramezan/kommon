package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.maniramezan.kommon.foundation.KommonLogger
import io.github.maniramezan.kommon.foundation.NoOpLogger
import io.github.maniramezan.kommon.tracking.ExposureLedger
import io.github.maniramezan.kommon.tracking.ExposurePolicy
import io.github.maniramezan.kommon.tracking.TrackingScope
import io.github.maniramezan.kommon.tracking.TrackingSink
import kotlinx.coroutines.delay

/** Current screen and container scope, or null outside a [TrackingScreen]. */
public val LocalTrackingScope: ProvidableCompositionLocal<TrackingScope?> = staticCompositionLocalOf { null }

/** Consumer-provided destination; defaults to a no-op. */
public val LocalTrackingSink: ProvidableCompositionLocal<TrackingSink> = staticCompositionLocalOf { TrackingSink {} }

/** Logger for invalid locations and sink failures; defaults to a no-op. */
public val LocalTrackingLogger: ProvidableCompositionLocal<KommonLogger> = staticCompositionLocalOf { NoOpLogger }

internal data class ExposureContext(
    val ledger: ExposureLedger,
    val policy: ExposurePolicy,
    val active: Boolean,
    val isResumed: () -> Boolean,
)

internal val LocalExposureContext = staticCompositionLocalOf<ExposureContext?> { null }
internal val LocalExposureDwell = staticCompositionLocalOf<suspend (Long) -> Unit> { { delay(it) } }
