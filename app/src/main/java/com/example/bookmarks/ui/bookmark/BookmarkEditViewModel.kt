package com.example.bookmarks.ui.bookmark

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookmarks.domain.model.Bookmark
import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.usecase.AddBookmarkUseCase
import com.example.bookmarks.domain.usecase.AddTagUseCase
import com.example.bookmarks.domain.usecase.CheckDuplicateUrlUseCase
import com.example.bookmarks.domain.usecase.GetBookmarkUseCase
import com.example.bookmarks.domain.usecase.LoadBookmarkDetailsUseCase
import com.example.bookmarks.domain.usecase.ObserveFoldersUseCase
import com.example.bookmarks.domain.usecase.ObserveTagsUseCase
import com.example.bookmarks.domain.usecase.SaveBookmarkDetailsUseCase
import com.example.bookmarks.domain.usecase.UpdateBookmarkUseCase
import com.example.bookmarks.util.TitleFetcher
import com.example.bookmarks.util.UrlValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookmarkEditUiState(
    val editingId: String? = null,
    val title: String = "",
    val url: String = "",
    val note: String = "",
    val isFavorite: Boolean = false,
    val folderId: String? = null,
    val selectedTagIds: Set<String> = emptySet(),
    val allFolders: List<Folder> = emptyList(),
    val allTags: List<Tag> = emptyList(),
    val titleError: String? = null,
    val urlError: String? = null,
    val isSaving: Boolean = false,
    val saved: Boolean = false,
    val loaded: Boolean = false,
)

@HiltViewModel
class BookmarkEditViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val getBookmark: GetBookmarkUseCase,
    private val loadDetails: LoadBookmarkDetailsUseCase,
    private val addBookmark: AddBookmarkUseCase,
    private val updateBookmark: UpdateBookmarkUseCase,
    private val checkDuplicateUrl: CheckDuplicateUrlUseCase,
    observeFolders: ObserveFoldersUseCase,
    observeTags: ObserveTagsUseCase,
    private val addTag: AddTagUseCase,
    private val saveDetails: SaveBookmarkDetailsUseCase,
    private val titleFetcher: TitleFetcher,
) : ViewModel() {

    private val editingId: String? = savedStateHandle[ARG_BOOKMARK_ID]
    private val prefillUrl: String? = savedStateHandle[ARG_PREFILL_URL]

    private val _uiState = MutableStateFlow(
        BookmarkEditUiState(
            editingId = editingId,
            url = prefillUrl.orEmpty(),
        ),
    )
    val uiState: StateFlow<BookmarkEditUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            observeFolders().catch { emit(emptyList()) }.collect { folders ->
                _uiState.update { it.copy(allFolders = folders) }
            }
        }
        viewModelScope.launch {
            observeTags().catch { emit(emptyList()) }.collect { tags ->
                _uiState.update { it.copy(allTags = tags) }
            }
        }
        if (editingId != null) {
            viewModelScope.launch {
                val details = loadDetails(editingId)
                if (details != null) {
                    val (bookmark, tagIds) = details
                    _uiState.update {
                        it.copy(
                            title = bookmark.title,
                            url = bookmark.url,
                            note = bookmark.note,
                            isFavorite = bookmark.isFavorite,
                            folderId = bookmark.folderId,
                            selectedTagIds = tagIds.toSet(),
                            loaded = true,
                        )
                    }
                } else {
                    _uiState.update { it.copy(loaded = true) }
                }
            }
        } else {
            _uiState.update { it.copy(loaded = true) }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, titleError = null) }

    fun onUrlChange(value: String) = _uiState.update { it.copy(url = value, urlError = null) }

    /** 抓取网页标题并预填（失败静默降级） */
    fun fetchTitle() {
        val url = UrlValidator.normalize(_uiState.value.url) ?: return
        viewModelScope.launch {
            titleFetcher.fetch(url)?.let { title ->
                if (_uiState.value.title.isBlank()) {
                    _uiState.update { it.copy(title = title) }
                }
            }
        }
    }

    fun onNoteChange(value: String) = _uiState.update { it.copy(note = value) }

    fun onFavoriteChange(value: Boolean) = _uiState.update { it.copy(isFavorite = value) }

    fun onFolderChange(value: String?) = _uiState.update { it.copy(folderId = value) }

    fun onTagToggle(tagId: String) = _uiState.update { state ->
        state.copy(
            selectedTagIds = if (tagId in state.selectedTagIds) state.selectedTagIds - tagId
            else state.selectedTagIds + tagId,
        )
    }

    fun createTag(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val (tag, _) = addTag(name)
            _uiState.update { it.copy(selectedTagIds = it.selectedTagIds + tag.id) }
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return

        val title = state.title.trim()
        if (title.isEmpty()) {
            _uiState.update { it.copy(titleError = "标题不能为空") }
            return
        }
        if (state.url.isBlank()) {
            _uiState.update { it.copy(urlError = "网址不能为空") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            when (val result = checkDuplicateUrl(state.url, state.editingId)) {
                is CheckDuplicateUrlUseCase.UrlCheckResult.Invalid -> {
                    _uiState.update { it.copy(isSaving = false, urlError = "网址格式不正确") }
                }

                is CheckDuplicateUrlUseCase.UrlCheckResult.Duplicate -> {
                    _uiState.update { it.copy(isSaving = false, urlError = "该网址已存在") }
                }

                is CheckDuplicateUrlUseCase.UrlCheckResult.Valid -> {
                    val id: String
                    val original: Bookmark? = state.editingId?.let { getBookmark(it) }
                    if (original != null) {
                        updateBookmark(original, title, result.url, state.note, state.isFavorite)
                        id = original.id
                    } else {
                        id = addBookmark(title, result.url, state.note, state.isFavorite).id
                    }
                    saveDetails(id, state.selectedTagIds.toList(), state.folderId)
                    _uiState.update { it.copy(isSaving = false, saved = true) }
                }
            }
        }
    }

    companion object {
        const val ARG_BOOKMARK_ID = "bookmarkId"
        const val ARG_PREFILL_URL = "prefillUrl"
    }
}
