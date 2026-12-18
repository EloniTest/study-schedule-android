package com.studyschedule.app.domain

/**
 * Сравнение версии из тега GitHub Release с установленной версией приложения.
 * Тег релиза должен иметь вид `vX.Y.Z`, установленная версия — `X.Y.Z`.
 */
object UpdateVersion {
    private val RELEASE_TAG_REGEX = Regex("""^v(\d+)\.(\d+)\.(\d+)$""")
    private val INSTALLED_VERSION_REGEX = Regex("""^(\d+)\.(\d+)\.(\d+)$""")

    fun isNewer(candidateTag: String, currentVersion: String): Boolean {
        val candidate = parse(RELEASE_TAG_REGEX, candidateTag.trim()) ?: return false
        val current = parse(INSTALLED_VERSION_REGEX, currentVersion.trim()) ?: return false
        return compare(candidate, current) > 0
    }

    fun displayVersion(tag: String): String = tag.removePrefix("v")

    private fun parse(regex: Regex, value: String): List<Int>? =
        regex.matchEntire(value)
            ?.groupValues
            ?.drop(1)
            ?.mapNotNull { it.toIntOrNull() }
            ?.takeIf { it.size == 3 }

    private fun compare(first: List<Int>, second: List<Int>): Int {
        for (index in 0 until 3) {
            val difference = first[index].compareTo(second[index])
            if (difference != 0) return difference
        }
        return 0
    }
}
