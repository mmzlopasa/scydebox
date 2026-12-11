package scydebox.core.model

/** A paired PC as the tablet remembers it. */
data class PcInfo(
    val id: String,
    val displayName: String,
    val online: Boolean,
    val lastSeenEpochMs: Long?,
)

enum class LinkKind { WIFI, USB }

enum class LinkState { CONNECTED, DEGRADED, OFFLINE }
