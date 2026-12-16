package io.github.maniramezan.kommon.tracking

/** Thread-safe set of identities observed during one screen appearance. */
public class ExposureLedger {
    private val exposed = mutableSetOf<Key>()

    /**
     * Returns true once for a location and caller identity. Positions and attributes are excluded,
     * so moving or updating an item does not create another exposure. Identity must have stable equality.
     */
    @Synchronized
    public fun markExposed(
        element: TrackedElement,
        identity: Any,
    ): Boolean = exposed.add(Key(element.screen, element.containers.toList(), element.component, identity))

    /** Starts a new appearance. */
    @Synchronized
    public fun reset(): Unit = exposed.clear()

    private data class Key(
        val screen: String,
        val containers: List<String>,
        val component: String?,
        val identity: Any,
    )
}
