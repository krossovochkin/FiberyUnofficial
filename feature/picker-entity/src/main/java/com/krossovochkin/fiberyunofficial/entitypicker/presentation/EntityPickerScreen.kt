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
package com.krossovochkin.fiberyunofficial.entitypicker.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.collectAsLazyPagingItems
import com.krossovochkin.core.presentation.resources.resolveNativeColor
import com.krossovochkin.core.presentation.resources.resolveNativeText
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.core.presentation.ui.toolbar.toolbarContentColor
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.entitypicker.R
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import kotlinx.coroutines.flow.collectLatest

@Composable
fun EntityPickerScreen(
    viewModel: EntityPickerViewModel,
    onBack: () -> Unit,
    onEntityPicked: (ParentEntityData, FiberyEntityData?) -> Unit,
) {
    val lazyItems = viewModel.entityItems.collectAsLazyPagingItems()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val toolbarState by viewModel.toolbarViewState.collectAsState(null)
    val snackbarHostState = remember { SnackbarHostState() }
    var isSearchExpanded by remember { mutableStateOf(true) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
        }
    }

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

    EntityPickerContent(
        toolbarViewState = toolbarState,
        searchQuery = searchQuery,
        isSearchExpanded = isSearchExpanded,
        focusRequester = focusRequester,
        itemCount = { lazyItems.itemCount },
        itemAt = { lazyItems[it] },
        isRefreshing = { lazyItems.loadState.refresh is LoadState.Loading },
        isAppending = { lazyItems.loadState.append is LoadState.Loading },
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onSearchQueryChange = { viewModel.onSearchQueryChanged(it) },
        onSearchExpandedChange = { isSearchExpanded = it },
        onCreateEntity = { viewModel.createEntity(onEntityPicked) },
        onEntityPicked = { onEntityPicked(viewModel.getParentEntityData(), it) },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntityPickerContent(
    toolbarViewState: ToolbarViewState?,
    searchQuery: String,
    isSearchExpanded: Boolean,
    focusRequester: FocusRequester,
    itemCount: () -> Int,
    itemAt: (Int) -> ListItem?,
    isRefreshing: () -> Boolean,
    isAppending: () -> Boolean,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSearchExpandedChange: (Boolean) -> Unit,
    onCreateEntity: () -> Unit,
    onEntityPicked: (FiberyEntityData) -> Unit,
) {
    val context = LocalContext.current

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            toolbarViewState?.let { state ->
                val toolbarContainerColor =
                    Color(context.resolveNativeColor(state.bgColor))
                val toolbarContentColor = toolbarContainerColor.toolbarContentColor()
                TopAppBar(
                    title = {
                        if (isSearchExpanded) {
                            TextField(
                                value = searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(id = R.string.picker_entity_search_hint),
                                        color = toolbarContentColor.copy(alpha = 0.7f)
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester),
                                singleLine = true,
                                maxLines = 1,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions.Default,
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChange("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Clear,
                                                contentDescription = "Clear search"
                                            )
                                        }
                                    }
                                },
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedTextColor = toolbarContentColor,
                                    unfocusedTextColor = toolbarContentColor,
                                    cursorColor = toolbarContentColor,
                                    focusedTrailingIconColor = toolbarContentColor,
                                    unfocusedTrailingIconColor = toolbarContentColor,
                                    focusedPlaceholderColor = toolbarContentColor.copy(alpha = 0.7f),
                                    unfocusedPlaceholderColor = toolbarContentColor.copy(alpha = 0.7f),
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent,
                                )
                            )
                        } else {
                            Text(
                                text = context.resolveNativeText(state.title).toString()
                            )
                        }
                    },
                    navigationIcon = {
                        if (isSearchExpanded) {
                            IconButton(onClick = {
                                onSearchQueryChange("")
                                onSearchExpandedChange(false)
                            }) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Close search"
                                )
                            }
                        } else {
                            IconButton(onClick = onBack) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    actions = {
                        if (!isSearchExpanded) {
                            IconButton(onClick = { onSearchExpandedChange(true) }) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = stringResource(id = R.string.picker_entity_search_hint)
                                )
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
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (searchQuery.isNotBlank()) {
                        item(key = "create-entity") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onCreateEntity)
                            ) {
                                Box(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.picker_entity_action_create_named,
                                            searchQuery
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                HorizontalDivider()
                            }
                        }
                    }

                    items(
                        count = itemCount(),
                        key = { index ->
                            val item = itemAt(index)
                            if (item is EntityPickerItem) item.entityData.id else index
                        }
                    ) { index ->
                        val item = itemAt(index)
                        if (item is EntityPickerItem) {
                            EntityPickerItemRow(
                                item = item,
                                onClick = { onEntityPicked(item.entityData) }
                            )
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
            }

            if (isRefreshing() && itemCount() == 0) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
fun EntityPickerItemRow(
    item: EntityPickerItem,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .padding(16.dp)
        ) {
            Text(
                text = item.title,
                style = MaterialTheme.typography.bodyLarge
            )
        }
        HorizontalDivider()
    }
}
