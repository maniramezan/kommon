package io.github.maniramezan.kommon.tracking

/** Rules for an individual location segment. */
public object TrackingIDRules {
    internal const val MAX_CONTAINERS = 3
    private val pattern = Regex("^[a-z][a-z0-9_]{0,23}$")

    /** Whether [value] is a lowercase identifier of at most 24 characters. */
    public fun isValid(value: String): Boolean = pattern.matches(value)
}
