package com.example.vkedu.presentation.viewmodel

data class ScreenshotViewerState(
    val screenshotUrls: List<String>,
    val selectedIndex: Int,
) {
    val currentUrl: String get() = screenshotUrls[selectedIndex]
    val position: Int get() = selectedIndex + 1
    val total: Int get() = screenshotUrls.size
    val hasPrevious: Boolean get() = selectedIndex > 0
    val hasNext: Boolean get() = selectedIndex < screenshotUrls.lastIndex
}
