package com.yuzuriha.inori.comics.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ContentBlockRepository(
    private val preferences: PreferencesRepository,
    private val store: ContentBlockStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _blocks = MutableStateFlow(ContentBlocks())
    val blocks: StateFlow<ContentBlocks> = _blocks.asStateFlow()

    init {
        scope.launch {
            preferences.preferences.collect { prefs ->
                _blocks.update { it.copy(blacklist = prefs.blacklist.toSet()) }
            }
        }
        scope.launch { refreshLists() }
    }

    suspend fun setBlacklist(values: List<String>) {
        _blocks.update { it.copy(blacklist = values.toSet()) }
        preferences.setBlacklist(values)
    }

    suspend fun insertTag(tag: String) {
        store.insertTag(tag)
        refreshLists()
    }

    suspend fun deleteTag(tag: String) {
        store.deleteTag(tag)
        refreshLists()
    }

    suspend fun insertWord(word: String) {
        store.insertWord(word)
        refreshLists()
    }

    suspend fun deleteWord(word: String) {
        store.deleteWord(word)
        refreshLists()
    }

    private suspend fun refreshLists() {
        val tags = store.tags()
        val words = store.words()
        _blocks.update {
            it.copy(blockedTags = tags.toSet(), blockedWords = words)
        }
    }
}
