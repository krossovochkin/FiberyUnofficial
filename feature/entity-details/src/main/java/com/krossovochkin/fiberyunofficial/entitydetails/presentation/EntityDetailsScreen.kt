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
package com.krossovochkin.fiberyunofficial.entitydetails.presentation

import android.util.TypedValue
import android.widget.TextView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarAction
import com.krossovochkin.core.presentation.ui.toolbar.ToolbarViewState
import com.krossovochkin.core.presentation.ui.toolbar.toolbarContentColor
import com.krossovochkin.core.presentation.resources.resolveNativeColor
import com.krossovochkin.core.presentation.resources.resolveNativeText
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityData
import com.krossovochkin.fiberyunofficial.domain.FiberyEntityTypeSchema
import com.krossovochkin.fiberyunofficial.domain.ParentEntityData
import com.krossovochkin.fiberyunofficial.ui.list.ListItem
import io.noties.markwon.Markwon
import kotlinx.coroutines.flow.collectLatest

private const val MARKDOWN_TEXT_SIZE_SP = 16f

@Composable
fun EntityDetailsScreen(
    viewModel: EntityDetailsViewModel,
    markwon: Markwon,
    onBack: () -> Unit,
    onEntitySelected: (FiberyEntityData) -> Unit,
    onEntityFieldEdit: (ParentEntityData, FiberyEntityData?) -> Unit,
    onEntityTypeSelected: (FiberyEntityTypeSchema, ParentEntityData) -> Unit,
    onSingleSelectFieldEdit:
    (ParentEntityData, com.krossovochkin.fiberyunofficial.domain.FieldData.SingleSelectFieldData) -> Unit,
    onMultiSelectFieldEdit:
    (ParentEntityData, com.krossovochkin.fiberyunofficial.domain.FieldData.MultiSelectFieldData) -> Unit,
    onEntityFieldClear: (ParentEntityData) -> Unit,
) {
    val items by viewModel.items.collectAsState(emptyList())
    val isLoading by viewModel.progress.collectAsState(false)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel.error) {
        viewModel.error.collectLatest { error ->
            snackbarHostState.showSnackbar(message = error.message ?: "Unknown error")
        }
    }

    LaunchedEffect(viewModel.navigation) {
        viewModel.navigation.collectLatest { event ->
            when (event) {
                is EntityDetailsViewModel.EntityDetailsNavigation.Back -> onBack()
            }
        }
    }

    EntityDetailsContent(
        toolbarViewState = viewModel.toolbarViewState,
        entityData = viewModel.entityData,
        items = items,
        isLoading = isLoading,
        markwon = markwon,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onDelete = { viewModel.deleteEntity() },
        onEntitySelected = onEntitySelected,
        onEntityFieldEdit = onEntityFieldEdit,
        onEntityTypeSelected = onEntityTypeSelected,
        onSingleSelectFieldEdit = onSingleSelectFieldEdit,
        onMultiSelectFieldEdit = onMultiSelectFieldEdit,
        onEntityFieldClear = onEntityFieldClear,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntityDetailsContent(
    toolbarViewState: ToolbarViewState,
    entityData: FiberyEntityData,
    items: List<ListItem>,
    isLoading: Boolean,
    markwon: Markwon,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    onEntitySelected: (FiberyEntityData) -> Unit,
    onEntityFieldEdit: (ParentEntityData, FiberyEntityData?) -> Unit,
    onEntityTypeSelected: (FiberyEntityTypeSchema, ParentEntityData) -> Unit,
    onSingleSelectFieldEdit:
    (ParentEntityData, com.krossovochkin.fiberyunofficial.domain.FieldData.SingleSelectFieldData) -> Unit,
    onMultiSelectFieldEdit:
    (ParentEntityData, com.krossovochkin.fiberyunofficial.domain.FieldData.MultiSelectFieldData) -> Unit,
    onEntityFieldClear: (ParentEntityData) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current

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
                            ToolbarAction.DELETE -> {
                                IconButton(onClick = onDelete) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete"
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
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                items(
                    count = items.size,
                    key = { index -> index }
                ) { index ->
                    val item = items[index]
                    when (item) {
                        is FieldHeaderItem -> Text(
                            text = item.title,
                            style = MaterialTheme.typography.headlineSmall,
                            modifier = Modifier.padding(16.dp)
                        )
                        is FieldTextItem -> Text(
                            text = "${item.title}: ${item.text}",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(16.dp)
                        )
                        is FieldUrlItem -> FieldLink(
                            title = item.title,
                            value = item.url,
                            isOpenAvailable = item.isOpenAvailable,
                            // there might be no app which can open the value
                            onClick = { runCatching { uriHandler.openUri(item.url) } }
                        )
                        is FieldEmailItem -> FieldLink(
                            title = item.title,
                            value = item.email,
                            isOpenAvailable = item.isOpenAvailable,
                            onClick = { runCatching { uriHandler.openUri("mailto:${item.email}") } }
                        )
                        is FieldRichTextItem -> FieldRichText(
                            item = item,
                            markwon = markwon
                        )
                        is FieldSingleSelectItem -> Text(
                            text = "${item.title}: ${item.text}",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSingleSelectFieldEdit(
                                        ParentEntityData(item.fieldSchema, entityData),
                                        item.singleSelectData
                                    )
                                }
                                .padding(16.dp)
                        )
                        is FieldMultiSelectItem -> Text(
                            text = "${item.title}: ${item.text}",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onMultiSelectFieldEdit(
                                        ParentEntityData(item.fieldSchema, entityData),
                                        item.multiSelectData
                                    )
                                }
                                .padding(16.dp)
                        )
                        is FieldRelationItem -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    item.entityData?.let(onEntitySelected)
                                        ?: onEntityFieldEdit(
                                            ParentEntityData(item.fieldSchema, entityData),
                                            null
                                        )
                                }
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${item.title}: ${item.entityName}",
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.isDeleteAvailable) {
                                IconButton(
                                    onClick = {
                                        onEntityFieldClear(
                                            ParentEntityData(item.fieldSchema, entityData)
                                        )
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Clear,
                                        contentDescription = "Clear"
                                    )
                                }
                            }
                        }
                        is FieldCollectionItem -> Text(
                            text = "${item.title}: ${item.countText}",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onEntityTypeSelected(
                                        item.entityTypeSchema,
                                        ParentEntityData(item.fieldSchema, entityData)
                                    )
                                }
                                .padding(16.dp)
                        )
                        is FieldCheckboxItem -> Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                // read only, exposes the state to accessibility services
                                .toggleable(
                                    value = item.value,
                                    enabled = false,
                                    role = Role.Checkbox,
                                    onValueChange = {}
                                )
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                            Checkbox(
                                checked = item.value,
                                onCheckedChange = null,
                                enabled = false
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }
    }
}

@Composable
private fun FieldLink(
    title: String,
    value: String,
    isOpenAvailable: Boolean,
    onClick: () -> Unit,
) {
    val linkStyle = SpanStyle(
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline
    )
    Text(
        text = buildAnnotatedString {
            append("$title: ")
            withStyle(linkStyle) { append(value) }
        },
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isOpenAvailable, onClick = onClick)
            .padding(16.dp)
    )
}

@Composable
private fun FieldRichText(
    item: FieldRichTextItem,
    markwon: Markwon,
) {
    val textColor = MaterialTheme.colorScheme.onSurface.toArgb()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        AndroidView(
            factory = { context ->
                TextView(context).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, MARKDOWN_TEXT_SIZE_SP)
                }
            },
            update = { textView ->
                textView.setTextColor(textColor)
                markwon.setMarkdown(textView, item.value)
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}
