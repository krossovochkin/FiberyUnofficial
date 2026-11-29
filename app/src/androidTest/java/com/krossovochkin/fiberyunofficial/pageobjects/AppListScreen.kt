package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText

object AppListScreen {

    val testAppItem: SemanticsMatcher = hasText("Test App") and hasClickAction()
}
