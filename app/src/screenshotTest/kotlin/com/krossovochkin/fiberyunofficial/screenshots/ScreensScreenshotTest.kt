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
package com.krossovochkin.fiberyunofficial.screenshots

import android.content.res.Configuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListContent
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListItem
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListContent
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListItem
import com.krossovochkin.fiberyunofficial.login.presentation.LoginContent
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme

private val apps = listOf("Projects", "CRM", "Wiki").map {
    AppListItem(appData = FiberyAppData(it), title = it)
}

private val entityTypes = listOf(
    "Task" to 0xFF4CAF50.toInt(),
    "Project" to 0xFF2196F3.toInt(),
    "Sprint" to 0xFFFF9800.toInt(),
).map { (name, color) ->
    EntityTypeListItem(
        entityTypeData = typeSchema("Projects/$name"),
        title = name,
        badgeBgColor = color
    )
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun AppListScreenPreview() {
    FiberyTheme {
        AppListContent(
            title = "Fibery",
            apps = apps,
            isLoading = false,
            snackbarHostState = remember { SnackbarHostState() },
            onAppSelected = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun AppListLoadingPreview() {
    FiberyTheme {
        AppListContent(
            title = "Fibery",
            apps = emptyList(),
            isLoading = true,
            snackbarHostState = remember { SnackbarHostState() },
            onAppSelected = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun EntityTypeListScreenPreview() {
    FiberyTheme {
        EntityTypeListContent(
            title = "Projects",
            entityTypes = entityTypes,
            isLoading = false,
            snackbarHostState = remember { SnackbarHostState() },
            onBack = {},
            onEntityTypeSelected = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun LoginEmptyPreview() {
    FiberyTheme {
        LoginContent(
            account = "",
            token = "",
            onAccountChange = {},
            onTokenChange = {},
            onLogin = {}
        )
    }
}

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun LoginFilledPreview() {
    FiberyTheme {
        LoginContent(
            account = "my-workspace",
            token = "token",
            onAccountChange = {},
            onTokenChange = {},
            onLogin = {}
        )
    }
}
