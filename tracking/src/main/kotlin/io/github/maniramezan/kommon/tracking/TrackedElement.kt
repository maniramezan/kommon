package io.github.maniramezan.kommon.tracking

/**
 * A location and its inherited data. Scope-created snapshots copy their collections.
 * Positions are caller-supplied, one-based indices; null means unspecified. A null
 * [component] denotes the innermost container itself.
 */
public data class TrackedElement(
    public val screen: String,
    public val containers: List<String>,
    public val containerPosition: Int?,
    public val component: String?,
    public val position: Int?,
    public val attributes: Map<String, TrackingValue>,
) {
    /** Invalid locations must never be emitted by a binding. */
    public val isValid: Boolean
        get() =
            TrackingIDRules.isValid(screen) &&
                containers.size <= TrackingIDRules.MAX_CONTAINERS &&
                containers.all(TrackingIDRules::isValid) &&
                (component == null || TrackingIDRules.isValid(component)) &&
                (component != null || containers.isNotEmpty())
}
