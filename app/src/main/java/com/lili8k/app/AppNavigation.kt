package com.lili8k.app

internal const val LILI_HOME_ROUTE = "HOME"

/** Add a destination without duplicating the current top entry. */
internal fun pushAppRoute(stack: List<String>, destination: String): List<String> {
    if (destination.isBlank()) return stack.ifEmpty { listOf(LILI_HOME_ROUTE) }
    val normalized = stack.ifEmpty { listOf(LILI_HOME_ROUTE) }
    return if (normalized.last() == destination) normalized else normalized + destination
}

/** Pop one screen; HOME is the stable fallback and is never popped away. */
internal fun popAppRoute(stack: List<String>): List<String> {
    val normalized = stack.ifEmpty { listOf(LILI_HOME_ROUTE) }
    return if (normalized.size > 1) normalized.dropLast(1) else listOf(LILI_HOME_ROUTE)
}
