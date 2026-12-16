package io.github.maniramezan.kommon.tracking

/** Minimum continuously visible area and dwell time required for an exposure. */
public data class ExposurePolicy(
    public val minVisibleFraction: Float = 0.5f,
    public val minDurationMs: Long = 500,
) {
    init {
        require(minVisibleFraction in 0f..1f)
        require(minDurationMs >= 0)
    }

    public companion object {
        /** Half visible for 500 milliseconds. */
        public val Default: ExposurePolicy = ExposurePolicy()
    }
}
