package com.example.bookmarks.ui.bookmark

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookmarks.domain.model.BookmarkFilter
import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.model.Folder
import com.example.bookmarks.domain.model.SortOption
import com.example.bookmarks.domain.model.Tag
import com.example.bookmarks.domain.usecase.DeleteBookmarkUseCase
import com.example.bookmarks.domain.usecase.FilterSortBookmarksUseCase
import com.example.bookmarks.domain.usecase.ObserveBookmarksWithTagsUseCase
import com.example.bookmarks.domain.usecase.ObserveFoldersUseCase
import com.example.bookmarks.domain.usecase.ObserveTagsUseCase
import com.example.bookmarks.domain.usecase.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BookmarkListUiState(
    val bookmarks: List<BookmarkWithTags> = emptyList(),
    val folders: List<Folder> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val query: String = "",
    val filter: BookmarkFilter = BookmarkFilter.All,
    val sort: SortOption = SortOption.UPDATED_DESC,
    val isLoading: Boolean = true,
)

@HiltViewModel
class BookmarkListViewModel @Inject constructor(
    observeBookmarks: ObserveBookmarksWithTagsUseCase,
    observeFolders: ObserveFoldersUseCase,
    observeTags: ObserveTagsUseCase,
    private val filterSort: FilterSortBookmarksUseCase,
    private val deleteBookmark: DeleteBookmarkUseCase,
    private val toggleFavorite: ToggleFavoriteUseCase,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    private val _filter = MutableStateFlow<BookmarkFilter>(BookmarkFilter.All)
    private val _sort = MutableStateFlow(SortOption.UPDATED_DESC)

    private data class ListPrefs(
        val query: String,
        val filter: BookmarkFilter,
        val sort: SortOption,
    )

    private val prefs = combine(_query, _filter, _sort) { query, filter, sort ->
        ListPrefs(query, filter, sort)
    }

    val uiState: StateFlow<BookmarkListUiState> = combine(
        observeBookmarks().catch { emit(emptyList()) },
        observeFolders().catch { emit(emptyList()) },
        observeTags().catch { emit(emptyList()) },
        prefs,
    ) { bookmarks, folders, tags, p ->
        BookmarkListUiState(
            bookmarks = filterSort(bookmarks, p.query, p.filter, p.sort),
            folders = folders,
            tags = tags,
            query = p.query,
            filter = p.filter,
            sort = p.sort,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BookmarkListUiState(),
    )

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun onFilterChange(filter: BookmarkFilter) {
        _filter.value = filter
    }

    fun onSortChange(sort: SortOption) {
        _sort.value = sort
    }

    fun delete(id: String) {
        viewModelScope.launch { deleteBookmark(id) }
    }

    fun toggleFavorite(id: String) {
        viewModelScope.launch { toggleFavorite(id) }
    }
}
