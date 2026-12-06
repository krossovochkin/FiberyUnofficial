/*
   Copyright 2020 Vasya Drobushkov

   Licensed under the Apache License, Version 2.0 (the \"License\");
   you may not use this file except in compliance with the License.
   You may obtain a copy of the License at

       http://www.apache.org/licenses/LICENSE-2.0

   Unless required by applicable law or agreed to in writing, software
   distributed under the License is distributed on an \"AS IS\" BASIS,
   WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
   See the License for the specific language governing permissions and
   limitations under the License.

 */
package com.krossovochkin.fiberyunofficial.entitylist.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import com.krossovochkin.core.presentation.resources.NativeColor
import com.krossovochkin.core.presentation.resources.resolveNativeColor
import com.krossovochkin.core.presentation.resources.resolveNativeText
import com.krossovochkin.fiberyunofficial.entitylist.R
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarAction
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.core.presentation.ui.toolbar.toolbarContentColor
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityFilterData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntitySortData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import kotlinx.coroutines.flow.collectLatest

@Composable
fun EntityListScreen(
    viewModel: EntityListViewModel,
    onBack: () -> Unit,
    onEntitySelected: (FiberyEntityData) -> Unit,
    onFilterEdit: (FiberyEntityTypeSchema, FiberyEntityFilterData?) -> Unit,
    onSortEdit: (FiberyEntityTypeSchema, FiberyEntitySortData?) -> Unit,
    onCreateEntity: (FiberyEntityTypeSchema, ParentEntityData?) -> Unit,
) {
    val lazyItems = viewModel.entityItems.collectAsLazyPagingItems()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.error) {
        viewModel.error.collectLatest { error ->
            snackbarHostState.showSnackbar(message = error.message ?: "Unknown error")
        }
    }

    LaunchedEffect(lazyItems) {
        snapshotFlow { lazyItems.loadState }.collect { states ->
            val error = (states.append as? LoadState.Error) ?: (states.refresh as? LoadState.Error)
            error?.let { viewModel.onError(Exception(it.error.message, it.error)) }
        }
    }

    EntityListContent(
        toolbarViewState = viewModel.toolbarViewState,
        fabColor = viewModel.getCreateFabViewState().bgColor,
        itemCount = { lazyItems.itemCount },
        itemAt = { lazyItems[it] },
        isRefreshing = { lazyItems.loadState.refresh is LoadState.Loading },
        isAppending = { lazyItems.loadState.append is LoadState.Loading },
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onFilter = { onFilterEdit(viewModel.getEntityType(), viewModel.getFilter()) },
        onSort = { onSortEdit(viewModel.getEntityType(), viewModel.getSort()) },
        onCreate = { onCreateEntity(viewModel.getEntityType(), viewModel.getParentEntityData()) },
        onEntitySelected = onEntitySelected,
        onRemoveRelation = { viewModel.removeRelation(it) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntityListContent(
    toolbarViewState: ToolbarViewState,
    fabColor: NativeColor,
    itemCount: () -> Int,
    itemAt: (Int) -> ListItem?,
    isRefreshing: () -> Boolean,
    isAppending: () -> Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onFilter: () -> Unit,
    onSort: () -> Unit,
    onCreate: () -> Unit,
    onEntitySelected: (FiberyEntityData) -> Unit,
    onRemoveRelation: (EntityListItem) -> Unit,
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
                actions = {
                    toolbarViewState.actions.forEach { action ->
                        when (action) {
                            ToolbarAction.FILTER -> {
                                IconButton(onClick = onFilter) {
                                    Icon(
                                        painter = painterResource(
                                            id = R.drawable.entity_list_ic_filter_list_white_24dp
                                        ),
                                        contentDescription = stringResource(id = R.string.entity_list_action_filter)
                                    )
                                }
                            }
                            ToolbarAction.SORT -> {
                                IconButton(onClick = onSort) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.entity_list_ic_sort_white_24dp),
                                        contentDescription = stringResource(id = R.string.entity_list_action_sort)
                                    )
                                }
                            }
                            else -> Unit
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = toolbarContainerColor,
                    titleContentColor = toolbarContentColor,
                    navigationIconContentColor = toolbarContentColor,
                    actionIconContentColor = toolbarContentColor
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreate,
                containerColor = Color(context.resolveNativeColor(fabColor)),
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(id = R.string.entity_list_entityList_create)
                )
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(
                    count = itemCount(),
                    key = { index ->
                        val item = itemAt(index)
                        if (item is EntityListItem) item.entityData.id else index
                    }
                ) { index ->
                    val item = itemAt(index)
                    if (item is EntityListItem) {
                        EntityListItemRow(
                            item = item,
                            onClick = { onEntitySelected(item.entityData) },
                            onRemoveRelation = { onRemoveRelation(item) }
                        )
                        HorizontalDivider()
                    }
                }

                if (isAppending()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }

            if (isRefreshing()) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
fun EntityListItemRow(
    item: EntityListItem,
    onClick: () -> Unit,
    onRemoveRelation: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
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

            if (item.isRemoveAvailable) {
                IconButton(onClick = onRemoveRelation) {
                    Icon(
                        imageVector = Icons.Default.Clear,
                        contentDescription = stringResource(
                            id = R.string.entity_list_content_description_remove_relation
                        )
                    )
                }
            }
        }
    }
}
