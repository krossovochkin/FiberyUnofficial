package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText

object EntityListScreen {

    val fullParentItem: SemanticsMatcher = hasText("Full parent") and hasClickAction()
}
