package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText

object EntityDetailsScreen {

    val deleteButton: SemanticsMatcher = hasContentDescription("Delete")
    val title: SemanticsMatcher = hasText("Full parent")

    /** A "name: value" row. */
    fun field(name: String): SemanticsMatcher = SemanticsMatcher("field '$name'") { node ->
        node.config.getOrNull(SemanticsProperties.Text)
            ?.any { text -> text.text.startsWith("$name: ") } == true
    }

    fun clearButton(field: String): SemanticsMatcher =
        hasContentDescription("Clear") and hasAnyAncestor(field(field))
}
