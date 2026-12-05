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
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.android.tools.screenshot.PreviewTest
import com.krossovochkin.fiberyfunofficial.test.domain.entityData
import com.krossovochkin.fiberyfunofficial.test.domain.typeSchema
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListItem
import com.krossovochkin.fiberyunofficial.applist.presentation.AppListItemRow
import com.krossovochkin.fiberyunofficial.domain.FiberyAppData
import com.krossovochkin.fiberyunofficial.domain.FiberyFileData
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListItem
import com.krossovochkin.fiberyunofficial.entitylist.presentation.EntityListItemRow
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerItem
import com.krossovochkin.fiberyunofficial.entitypicker.presentation.EntityPickerItemRow
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListItem
import com.krossovochkin.fiberyunofficial.entitytypelist.presentation.EntityTypeListItemRow
import com.krossovochkin.fiberyunofficial.ui.FiberyTheme
import com.krossovochkin.filelist.presentation.FileListItem
import com.krossovochkin.filelist.presentation.FileListItemRow

private val schema = typeSchema("Projects/Task")
private val entity = entityData(schema, title = "Write the release notes")

@PreviewTest
@Preview(name = "light", showBackground = true)
@Preview(name = "dark", showBackground = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ListRowsPreview() {
    FiberyTheme {
        Column {
            AppListItemRow(
                item = AppListItem(appData = FiberyAppData("Projects"), title = "Projects"),
                onClick = {}
            )
            EntityTypeListItemRow(
                item = EntityTypeListItem(
                    entityTypeData = schema,
                    title = "Task",
                    badgeBgColor = 0xFF4CAF50.toInt()
                ),
                onClick = {}
            )
            EntityListItemRow(
                item = EntityListItem(
                    entityData = entity,
                    title = entity.title,
                    isRemoveAvailable = false
                ),
                onClick = {},
                onRemoveRelation = {}
            )
            EntityListItemRow(
                item = EntityListItem(
                    entityData = entity,
                    title = entity.title,
                    isRemoveAvailable = true
                ),
                onClick = {},
                onRemoveRelation = {}
            )
            EntityPickerItemRow(
                item = EntityPickerItem(entityData = entity, title = entity.title),
                onClick = {}
            )
            FileListItemRow(
                item = FileListItem(
                    title = "report.pdf",
                    fileData = FiberyFileData(
                        id = "file-id",
                        title = "report.pdf",
                        secret = "secret",
                        schema = schema
                    )
                ),
                onDownloadClick = {}
            )
        }
    }
}
