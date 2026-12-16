package io.github.maniramezan.kommon.tracking

/** Receives observations. Consumers supply the transport and mapping. */
public fun interface TrackingSink {
    /** Receives one observation. */
    public fun track(event: TrackingEvent)
}
