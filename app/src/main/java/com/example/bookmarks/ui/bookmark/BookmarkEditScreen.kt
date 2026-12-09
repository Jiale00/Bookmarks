package com.example.bookmarks.ui.bookmark

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.bookmarks.ui.folder.FolderNode
import com.example.bookmarks.ui.folder.buildFolderTree

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarkEditScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BookmarkEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onBack()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = if (uiState.editingId == null) "添加书签" else "编辑书签") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "返回")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("标题") },
                placeholder = { Text("书签标题") },
                isError = uiState.titleError != null,
                supportingText = uiState.titleError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            OutlinedTextField(
                value = uiState.url,
                onValueChange = viewModel::onUrlChange,
                label = { Text("网址") },
                placeholder = { Text("https://example.com") },
                isError = uiState.urlError != null,
                supportingText = uiState.urlError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    TextButton(onClick = viewModel::fetchTitle) { Text("抓取标题") }
                },
            )

            OutlinedTextField(
                value = uiState.note,
                onValueChange = viewModel::onNoteChange,
                label = { Text("备注") },
                placeholder = { Text("可选") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = uiState.isFavorite,
                    onCheckedChange = viewModel::onFavoriteChange,
                )
                Text("标记为收藏")
            }

            // 文件夹选择（下拉菜单按树形层级缩进）
            FolderSelector(
                folders = uiState.allFolders,
                selectedId = uiState.folderId,
                onSelect = viewModel::onFolderChange,
            )

            // 标签多选 + 新建
            TagSelector(
                tags = uiState.allTags,
                selectedIds = uiState.selectedTagIds,
                onToggle = viewModel::onTagToggle,
                onCreate = viewModel::createTag,
            )

            Button(
                onClick = viewModel::save,
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = if (uiState.isSaving) "保存中…" else "保存")
            }
        }
    }
}

@Composable
private fun FolderSelector(
    folders: List<com.example.bookmarks.domain.model.Folder>,
    selectedId: String?,
    onSelect: (String?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val nodes = remember(folders) { buildFolderTree(folders) }
    val currentName = nodes.firstOrNull { it.folder.id == selectedId }?.folder?.name ?: "未分类"

    Column {
        Text("文件夹", style = MaterialTheme.typography.labelLarge)
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            androidx.compose.material3.DropdownMenuItem(
                text = { Text("未分类") },
                onClick = { onSelect(null); expanded = false },
            )
            nodes.forEach { node ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text("${"　".repeat(node.depth)}${node.folder.name}") },
                    onClick = { onSelect(node.folder.id); expanded = false },
                )
            }
        }
        TextButton(onClick = { expanded = true }) {
            Text("当前：📁 $currentName")
        }
    }
}

@Composable
private fun TagSelector(
    tags: List<com.example.bookmarks.domain.model.Tag>,
    selectedIds: Set<String>,
    onToggle: (String) -> Unit,
    onCreate: (String) -> Unit,
) {
    var newTag by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("标签", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            tags.forEach { tag ->
                FilterChip(
                    selected = tag.id in selectedIds,
                    onClick = { onToggle(tag.id) },
                    label = { Text("# ${tag.name}") },
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTag,
                onValueChange = { newTag = it },
                label = { Text("新建标签") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = {
                    if (newTag.isNotBlank()) {
                        onCreate(newTag)
                        newTag = ""
                    }
                },
            ) {
                Text("添加")
            }
        }
    }
}
