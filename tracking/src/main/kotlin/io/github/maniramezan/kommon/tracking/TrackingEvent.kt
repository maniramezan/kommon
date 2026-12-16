package io.github.maniramezan.kommon.tracking

/** An observation of a location. */
public sealed interface TrackingEvent {
    /** The observed location. */
    public val element: TrackedElement

    /** A location met the visibility and dwell requirements. */
    public data class Viewed(
        override val element: TrackedElement,
    ) : TrackingEvent

    /** A location was activated by the caller. */
    public data class Tapped(
        override val element: TrackedElement,
    ) : TrackingEvent
}
