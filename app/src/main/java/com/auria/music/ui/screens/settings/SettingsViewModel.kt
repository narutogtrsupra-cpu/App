package com.auria.music.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.auria.music.data.local.cache.ImageCacheManager
import com.auria.music.domain.model.StreamQuality
import com.auria.music.domain.repository.SearchHistoryRepository
import com.auria.music.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SettingsMessage { SearchHistoryCleared, CacheCleared }

/** Settings actions other than appearance (appearance lives in ThemeSettingsViewModel). */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
    private val searchHistory: SearchHistoryRepository,
    private val imageCache: ImageCacheManager,
) : ViewModel() {

    private val _cacheBytes = MutableStateFlow(0L)
    val cacheBytes: StateFlow<Long> = _cacheBytes.asStateFlow()

    private val _messages = MutableSharedFlow<SettingsMessage>(extraBufferCapacity = 2)
    val messages: SharedFlow<SettingsMessage> = _messages.asSharedFlow()

    init {
        refreshCacheSize()
    }

    fun refreshCacheSize() {
        viewModelScope.launch { _cacheBytes.value = imageCache.sizeBytes() }
    }

    fun setStreamQuality(quality: StreamQuality) {
        viewModelScope.launch { settings.setStreamQuality(quality) }
    }

    fun clearSearchHistory() {
        viewModelScope.launch {
            searchHistory.clear()
            _messages.tryEmit(SettingsMessage.SearchHistoryCleared)
        }
    }

    fun clearImageCache() {
        viewModelScope.launch {
            imageCache.clear()
            _cacheBytes.value = imageCache.sizeBytes()
            _messages.tryEmit(SettingsMessage.CacheCleared)
        }
    }
}
