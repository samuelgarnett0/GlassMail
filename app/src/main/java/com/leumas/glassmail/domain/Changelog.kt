package com.leumas.glassmail.domain

import org.json.JSONArray

data class Release(val version: String, val date: String, val title: String, val changes: List<String>)

/**
 * Everything that's changed, newest first. Shown in Settings → What's new, once as a popup after an update,
 * and used by CI as the notes for each GitHub release (which the in-app updater shows before updating).
 *
 * The notes live in `app/src/main/resources/changelog.json`: add a new entry at the top with every update.
 */
object Changelog {
    val releases: List<Release> by lazy {
        runCatching {
            val text = Changelog::class.java.getResourceAsStream("/changelog.json")!!.bufferedReader().use { it.readText() }
            parse(text)
        }.getOrElse { listOf(Release("?", "", "Changelog unavailable", emptyList())) }
    }

    val latest: Release get() = releases.first()

    fun parse(json: String): List<Release> {
        val arr = JSONArray(json)
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val changes = o.getJSONArray("changes")
            Release(
                version = o.getString("version"),
                date = o.optString("date"),
                title = o.optString("title"),
                changes = (0 until changes.length()).map { changes.getString(it) }
            )
        }
    }
}
