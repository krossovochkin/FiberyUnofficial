package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isToggleable

object MultiSelectDialog {

    /** The ancestor check excludes the checkbox of the details behind the dialog. */
    val option: SemanticsMatcher = isToggleable() and hasAnyAncestor(isDialog())
    val confirmButton: SemanticsMatcher = hasText("OK") and hasClickAction()
    val cancelButton: SemanticsMatcher = hasText("Cancel") and hasClickAction()
}
