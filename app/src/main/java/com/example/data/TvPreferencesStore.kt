package com.example.data

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

class TvPreferencesStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadSettings(): TvSettings {
        val rawUrl = prefs.getString(KEY_HOME_URL, DEFAULT_STARDUSTY_URL).orEmpty()
        return TvSettings(
            homeUrl = normalizeUrl(rawUrl),
            autoLaunchStream = prefs.getBoolean(KEY_AUTO_LAUNCH, false),
            popupGuardEnabled = prefs.getBoolean(KEY_POPUP_GUARD, true),
            keepScreenOn = prefs.getBoolean(KEY_KEEP_SCREEN_ON, true),
            cursorSpeed = prefs.getFloat(KEY_CURSOR_SPEED, 1.0f).coerceIn(0.5f, 2.0f),
            textZoomPercent = prefs.getInt(KEY_TEXT_ZOOM, 100).coerceIn(85, 140),
            userAgentMode = UserAgentMode.fromId(prefs.getString(KEY_USER_AGENT_MODE, UserAgentMode.DESKTOP_HD.id)),
        )
    }

    fun saveSettings(settings: TvSettings) {
        prefs.edit()
            .putString(KEY_HOME_URL, normalizeUrl(settings.homeUrl))
            .putBoolean(KEY_AUTO_LAUNCH, settings.autoLaunchStream)
            .putBoolean(KEY_POPUP_GUARD, settings.popupGuardEnabled)
            .putBoolean(KEY_KEEP_SCREEN_ON, settings.keepScreenOn)
            .putFloat(KEY_CURSOR_SPEED, settings.cursorSpeed.coerceIn(0.5f, 2.0f))
            .putInt(KEY_TEXT_ZOOM, settings.textZoomPercent.coerceIn(85, 140))
            .putString(KEY_USER_AGENT_MODE, settings.userAgentMode.id)
            .apply()
    }

    fun loadBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (url.isNotEmpty()) {
                        add(
                            BookmarkItem(
                                url = url,
                                title = obj.optString("title").ifBlank { url },
                                savedAtMs = obj.optLong("savedAtMs", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveBookmarks(items: List<BookmarkItem>) {
        val array = JSONArray()
        items.take(MAX_BOOKMARKS).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("savedAtMs", item.savedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }

    fun loadHistory(): List<HistoryItem> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val url = obj.optString("url").trim()
                    if (url.isNotEmpty()) {
                        add(
                            HistoryItem(
                                url = url,
                                title = obj.optString("title").ifBlank { url },
                                visitedAtMs = obj.optLong("visitedAtMs", 0L),
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveHistory(items: List<HistoryItem>) {
        val array = JSONArray()
        items.take(MAX_HISTORY).forEach { item ->
            array.put(
                JSONObject().apply {
                    put("url", item.url)
                    put("title", item.title)
                    put("visitedAtMs", item.visitedAtMs)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "stardusty_tv_prefs"
        private const val KEY_HOME_URL = "home_url"
        private const val KEY_AUTO_LAUNCH = "auto_launch"
        private const val KEY_POPUP_GUARD = "popup_guard"
        private const val KEY_KEEP_SCREEN_ON = "keep_screen_on"
        private const val KEY_CURSOR_SPEED = "cursor_speed"
        private const val KEY_TEXT_ZOOM = "text_zoom"
        private const val KEY_USER_AGENT_MODE = "user_agent_mode"
        private const val KEY_BOOKMARKS = "bookmarks_json"
        private const val KEY_HISTORY = "history_json"
        private const val MAX_BOOKMARKS = 60
        private const val MAX_HISTORY = 80

        fun normalizeUrl(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return DEFAULT_STARDUSTY_URL
            return if (trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true)
            ) {
                trimmed
            } else {
                "https://$trimmed"
            }
        }
    }
}
