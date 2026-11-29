package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasSetTextAction

object EntityPickerScreen {

    val searchField: SemanticsMatcher = hasSetTextAction()
    val item: SemanticsMatcher = hasClickAction() and hasAnyAncestor(hasScrollToNodeAction())
}
