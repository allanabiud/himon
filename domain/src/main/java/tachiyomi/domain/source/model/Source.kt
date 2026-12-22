package tachiyomi.domain.source.model

data class Source(
    val id: Long,
    val lang: String,
    val name: String,
    val supportsLatest: Boolean,
    val isStub: Boolean,
    val isPinned: Boolean = false,
) {

    val visualName: String
        get() = when {
            lang.isEmpty() -> name
            else -> "$name (${lang.uppercase()})"
        }

    /** Whether [lang] names a language, rather than standing for several or none. */
    val hasLanguage: Boolean
        get() = lang !in setOf("", "all", "other")
}
