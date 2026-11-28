package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText

object EntityDetailsScreen {

    val deleteButton: SemanticsMatcher = hasContentDescription("Delete")
    val title: SemanticsMatcher = hasText("Full parent")
}
