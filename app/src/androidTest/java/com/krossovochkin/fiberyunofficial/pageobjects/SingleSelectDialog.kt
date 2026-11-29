package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelectable

object SingleSelectDialog {

    /** Radio buttons are selectable too, but only the option rows have a text. */
    val option: SemanticsMatcher =
        isSelectable() and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text)
    val confirmButton: SemanticsMatcher = hasText("OK") and hasClickAction()
}
