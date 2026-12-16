package io.github.maniramezan.kommon.testing

import io.github.maniramezan.kommon.tracking.TrackingEvent
import io.github.maniramezan.kommon.tracking.TrackingSink

/** Thread-safe in-memory sink for consumer tests. */
public class RecordingTrackingSink : TrackingSink {
    private val recorded = mutableListOf<TrackingEvent>()

    /** Snapshot of observations in arrival order. */
    public val events: List<TrackingEvent>
        @Synchronized get() = recorded.toList()

    @Synchronized
    override fun track(event: TrackingEvent) {
        recorded.add(event)
    }
}
