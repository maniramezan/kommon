package io.github.maniramezan.kommon.tracking

/** Typed, caller-owned data attached to a location. */
public sealed interface TrackingValue {
    /** Text value. */
    public data class StringValue(
        public val value: String,
    ) : TrackingValue

    /** Integer value. */
    public data class IntValue(
        public val value: Int,
    ) : TrackingValue

    /** Floating-point value. */
    public data class DoubleValue(
        public val value: Double,
    ) : TrackingValue

    /** Boolean value. */
    public data class BoolValue(
        public val value: Boolean,
    ) : TrackingValue
}
