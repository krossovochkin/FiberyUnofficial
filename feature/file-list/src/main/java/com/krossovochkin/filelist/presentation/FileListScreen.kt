/*
   Copyright 2020 Vasya Drobushkov

   Licensed under the Apache License, Version 2.0 (the "License");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an "AS IS" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.

 */
package com.krossovochkin.filelist.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.krossovochkin.core.presentation.resources.resolveNativeColor
import com.krossovochkin.core.presentation.resources.resolveNativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.core.presentation.ui.toolbar.toolbarContentColor
import com.krossovochkin.filelist.R
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import kotlinx.coroutines.flow.collectLatest

@Composable
fun FileListScreen(
    viewModel: FileListViewModel,
    onBack: () -> Unit,
) {
    val lazyItems = viewModel.entityItems.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.error) {
        viewModel.error.collectLatest { error ->
            snackbarHostState.showSnackbar(message = error.message ?: "Unknown error")
        }
    }

    LaunchedEffect(viewModel.navigation) {
        viewModel.navigation.collectLatest { event ->
            when (event) {
                is FileListNavEvent.BackEvent -> onBack()
            }
        }
    }

    LaunchedEffect(lazyItems) {
        snapshotFlow { lazyItems.loadState }.collect { states ->
            val error = (states.append as? LoadState.Error) ?: (states.refresh as? LoadState.Error)
            error?.let { viewModel.onError(Exception(it.error.message, it.error)) }
        }
    }

    FileListContent(
        toolbarViewState = viewModel.toolbarViewState,
        itemCount = { lazyItems.itemCount },
        itemAt = { lazyItems[it] },
        isRefreshing = { lazyItems.loadState.refresh is LoadState.Loading },
        isAppending = { lazyItems.loadState.append is LoadState.Loading },
        snackbarHostState = snackbarHostState,
        onBack = { viewModel.onBackPressed() },
        onDownload = { viewModel.downloadFile(it.fileData) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FileListContent(
    toolbarViewState: ToolbarViewState,
    itemCount: () -> Int,
    itemAt: (Int) -> ListItem?,
    isRefreshing: () -> Boolean,
    isAppending: () -> Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onDownload: (FileListItem) -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            val toolbarContainerColor =
                Color(context.resolveNativeColor(toolbarViewState.bgColor))
            val toolbarContentColor = toolbarContainerColor.toolbarContentColor()
            TopAppBar(
                title = {
                    Text(
                        text = context.resolveNativeText(toolbarViewState.title).toString()
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = toolbarContainerColor,
                    titleContentColor = toolbarContentColor,
                    navigationIconContentColor = toolbarContentColor,
                    actionIconContentColor = toolbarContentColor
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(
                    count = itemCount(),
                    key = { index ->
                        val item = itemAt(index)
                        if (item is FileListItem) item.fileData.id else index
                    }
                ) { index ->
                    val item = itemAt(index)
                    if (item is FileListItem) {
                        FileListItemRow(
                            item = item,
                            onDownloadClick = { onDownload(item) }
                        )
                        HorizontalDivider()
                    }
                }

                if (isAppending()) {
                    item {
                        CircularProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        )
                    }
                }
            }

            if (isRefreshing()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }
    }
}

@Composable
fun FileListItemRow(
    item: FileListItem,
    onDownloadClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        )
        IconButton(onClick = onDownloadClick) {
            Icon(
                painter = painterResource(id = R.drawable.file_list_ic_baseline_cloud_download_24),
                contentDescription = stringResource(
                    id = R.string.file_list_content_description_download
                )
            )
        }
    }
}
