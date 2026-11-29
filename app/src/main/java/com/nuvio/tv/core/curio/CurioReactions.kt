package com.nuvio.tv.core.curio

/**
 * What this profile has said about titles: loved, liked, or never show me this again.
 *
 * Kept per profile and keyed by [curioKey], so a reaction follows a title across addons that
 * spell its id differently, and so two profiles on the same TV keep separate opinions.
 */
data class CurioReactions(
    val loved: Set<String> = emptySet(),
    val liked: Set<String> = emptySet(),
    val hidden: Set<String> = emptySet(),
) {
    fun isHidden(key: String): Boolean = key in hidden

    /** How much a reaction lifts a title in the ranking. Hidden titles are never scored. */
    fun strength(key: String): Double = when (key) {
        in loved -> 1.5
        in liked -> 0.8
        else -> 0.0
    }

    /**
     * Applies a reaction, clearing any opposing one: a title cannot be both loved and liked, and
     * hiding it removes it from both.
     */
    fun withReaction(key: String, reaction: CurioReaction): CurioReactions = when (reaction) {
        CurioReaction.Loved -> copy(
            loved = loved + key,
            liked = liked - key,
            hidden = hidden - key,
        )
        CurioReaction.Liked -> copy(
            liked = liked + key,
            loved = loved - key,
            hidden = hidden - key,
        )
        CurioReaction.Hidden -> copy(
            hidden = hidden + key,
            loved = loved - key,
            liked = liked - key,
        )
        CurioReaction.Cleared -> copy(
            loved = loved - key,
            liked = liked - key,
            hidden = hidden - key,
        )
    }
}

enum class CurioReaction { Loved, Liked, Hidden, Cleared }
