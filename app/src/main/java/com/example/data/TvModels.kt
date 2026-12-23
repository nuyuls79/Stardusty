package com.example.data

const val DEFAULT_STARDUSTY_URL = "https://stardusty.net"

enum class AppScreen {
    HOME,
    STREAM,
    BOOKMARKS,
    HISTORY,
    SETTINGS,
    HELP,
}

enum class RemoteInputMode {
    CURSOR,
    SCROLL,
}

enum class UserAgentMode(
    val id: String,
    val labelResName: String,
    val userAgent: String,
) {
    DESKTOP_HD(
        id = "desktop",
        labelResName = "card_desktop_mode",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    ),
    SMART_TV(
        id = "tv",
        labelResName = "card_tv_mode",
        userAgent = "Mozilla/5.0 (Linux; Android 12; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Safari/537.36",
    ),
    MOBILE(
        id = "mobile",
        labelResName = "card_mobile_mode",
        userAgent = "Mozilla/5.0 (Linux; Android 12; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36",
    ),
    ;

    companion object {
        fun fromId(id: String?): UserAgentMode = entries.firstOrNull { it.id == id } ?: DESKTOP_HD
    }
}

data class BookmarkItem(
    val url: String,
    val title: String,
    val savedAtMs: Long,
)

data class HistoryItem(
    val url: String,
    val title: String,
    val visitedAtMs: Long,
)

data class TvSettings(
    val homeUrl: String = DEFAULT_STARDUSTY_URL,
    val autoLaunchStream: Boolean = false,
    val popupGuardEnabled: Boolean = true,
    val keepScreenOn: Boolean = true,
    val cursorSpeed: Float = 1.0f,
    val textZoomPercent: Int = 100,
    val userAgentMode: UserAgentMode = UserAgentMode.DESKTOP_HD,
)

data class OsdMessage(
    val text: String,
    val id: Long = System.nanoTime(),
    val isWarning: Boolean = false,
)

data class TvUiState(
    val currentScreen: AppScreen = AppScreen.HOME,
    val settings: TvSettings = TvSettings(),
    val bookmarks: List<BookmarkItem> = emptyList(),
    val history: List<HistoryItem> = emptyList(),
    val isOnline: Boolean = true,
    val activeStreamUrl: String = DEFAULT_STARDUSTY_URL,
    val currentPageTitle: String = "Stardusty",
    val pendingLoadUrl: String? = null,
    val loadProgress: Int = 0,
    val isPageLoading: Boolean = false,
    val hasPageError: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isVideoFullscreen: Boolean = false,
    val isStreamDrawerOpen: Boolean = false,
    val isStreamChromeVisible: Boolean = true,
    val remoteInputMode: RemoteInputMode = RemoteInputMode.CURSOR,
    val blockedPopupCount: Int = 0,
    val osdMessage: OsdMessage? = null,
) {
    val isCurrentPageBookmarked: Boolean
        get() = bookmarks.any { it.url == activeStreamUrl }

    val lastWatchedItem: HistoryItem?
        get() = history.firstOrNull()
}
