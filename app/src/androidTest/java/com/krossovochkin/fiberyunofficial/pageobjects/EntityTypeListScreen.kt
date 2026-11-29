package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText

object EntityTypeListScreen {

    val parentItem: SemanticsMatcher = hasText("Parent") and hasClickAction()
}
