package io.github.maniramezan.kommon.tracking

/** A stable, caller-defined identifier for a screen, container, or component. */
public interface TrackingID {
    /** Lowercase identifier governed by [TrackingIDRules]. */
    public val value: String
}
