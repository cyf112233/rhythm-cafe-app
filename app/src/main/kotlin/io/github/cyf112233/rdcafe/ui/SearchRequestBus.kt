package io.github.cyf112233.rdcafe.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Bridges tag clicks from pushed detail pages to the main shell's search tab.
 */
class SearchRequestBus {
    private val _tag = MutableStateFlow<String?>(null)
    val tag: StateFlow<String?> = _tag.asStateFlow()

    fun requestTag(tag: String) {
        _tag.value = tag
    }

    fun consume() {
        _tag.value = null
    }
}
