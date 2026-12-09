package com.example.bookmarks.ui.bookmark

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import com.example.bookmarks.ui.components.AppIcons
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bookmarks.domain.model.BookmarkFilter
import com.example.bookmarks.domain.model.BookmarkWithTags
import com.example.bookmarks.domain.model.SortOption
import com.example.bookmarks.ui.components.FaviconView
import com.example.bookmarks.util.BrowserLauncher
import com.example.bookmarks.util.UrlValidator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkListScreen(
    onAddClick: () -> Unit,
    onEditClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookmarkListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var isGrid by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val browserLauncher = remember(context) { BrowserLauncher(context) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text("我的书签") },
                actions = {
                    IconButton(onClick = { isGrid = !isGrid }) {
                        Icon(
                            if (isGrid) Icons.Filled.List else AppIcons.GridView,
                            contentDescription = if (isGrid) "列表视图" else "网格视图",
                        )
                    }
                    Box {
                        IconButton(onClick = { sortMenuExpanded = true }) {
                            Icon(Icons.Filled.Menu, contentDescription = "排序")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false },
                        ) {
                            SortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(sortLabel(option)) },
                                    onClick = {
                                        viewModel.onSortChange(option)
                                        sortMenuExpanded = false
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddClick) {
                Icon(Icons.Filled.Add, contentDescription = "添加书签")
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = { Text("搜索标题、网址、备注或标签") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )

            FilterChipsRow(
                uiState = uiState,
                onFilterChange = viewModel::onFilterChange,
            )

            Box(modifier = Modifier.fillMaxSize()) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }

                    uiState.bookmarks.isEmpty() -> {
                        EmptyState(modifier = Modifier.align(Alignment.Center))
                    }

                    isGrid -> {
                        LazyVerticalGrid(
                            columns = GridCells.Adaptive(minSize = 160.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            gridItems(items = uiState.bookmarks, key = { it.bookmark.id }) { item ->
                                BookmarkCard(
                                    item = item,
                                    onClick = { browserLauncher.open(item.bookmark.url) },
                                    onEditClick = { onEditClick(item.bookmark.id) },
                                    onDeleteClick = { viewModel.delete(item.bookmark.id) },
                                    onFavoriteClick = { viewModel.toggleFavorite(item.bookmark.id) },
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(items = uiState.bookmarks, key = { it.bookmark.id }) { item ->
                                BookmarkCard(
                                    item = item,
                                    onClick = { browserLauncher.open(item.bookmark.url) },
                                    onEditClick = { onEditClick(item.bookmark.id) },
                                    onDeleteClick = { viewModel.delete(item.bookmark.id) },
                                    onFavoriteClick = { viewModel.toggleFavorite(item.bookmark.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipsRow(
    uiState: BookmarkListUiState,
    onFilterChange: (BookmarkFilter) -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChipItem("全部", uiState.filter is BookmarkFilter.All) {
                onFilterChange(BookmarkFilter.All)
            }
            FilterChipItem("收藏", uiState.filter is BookmarkFilter.Favorites) {
                onFilterChange(BookmarkFilter.Favorites)
            }
            FilterChipItem("未分类", uiState.filter is BookmarkFilter.Unfiled) {
                onFilterChange(BookmarkFilter.Unfiled)
            }
            Box {
                AssistChip(
                    onClick = { menuExpanded = true },
                    label = {
                        Text(
                            when (val f = uiState.filter) {
                                is BookmarkFilter.ByFolder ->
                                    "文件夹: ${uiState.folders.firstOrNull { it.id == f.folderId }?.name ?: "?"}"

                                is BookmarkFilter.ByTag ->
                                    "标签: ${uiState.tags.firstOrNull { it.id == f.tagId }?.name ?: "?"}"

                                else -> "更多筛选"
                            },
                        )
                    },
                )
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    uiState.folders.forEach { folder ->
                        DropdownMenuItem(
                            text = { Text("📁 ${folder.name}") },
                            onClick = {
                                onFilterChange(BookmarkFilter.ByFolder(folder.id))
                                menuExpanded = false
                            },
                        )
                    }
                    uiState.tags.forEach { tag ->
                        DropdownMenuItem(
                            text = { Text("# ${tag.name}") },
                            onClick = {
                                onFilterChange(BookmarkFilter.ByTag(tag.id))
                                menuExpanded = false
                            },
                        )
                    }
                    if (uiState.folders.isEmpty() && uiState.tags.isEmpty()) {
                        DropdownMenuItem(
                            text = { Text("暂无文件夹或标签") },
                            onClick = { menuExpanded = false },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterChipItem(label: String, selected: Boolean, onClick: () -> Unit) {
    AssistChip(
        onClick = onClick,
        label = { Text(label) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surface,
        ),
    )
}

@Composable
private fun BookmarkCard(
    item: BookmarkWithTags,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onFavoriteClick: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                FaviconView(url = item.bookmark.url, title = item.bookmark.title)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = item.bookmark.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = UrlValidator.extractDomain(item.bookmark.url),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (item.tags.isNotEmpty()) {
                Text(
                    text = item.tags.joinToString(" ") { "#${it.name}" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton(onClick = onFavoriteClick) {
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = if (item.bookmark.isFavorite) "取消收藏" else "收藏",
                        tint = if (item.bookmark.isFavorite) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Filled.Edit, contentDescription = "编辑", modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除", modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("还没有书签", style = MaterialTheme.typography.titleMedium)
        Text(
            "点击右下角的 + 添加第一个书签",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun sortLabel(option: SortOption) = when (option) {
    SortOption.CREATED_DESC -> "创建时间（最新）"
    SortOption.UPDATED_DESC -> "更新时间（最新）"
    SortOption.TITLE_ASC -> "标题（拼音）"
}
