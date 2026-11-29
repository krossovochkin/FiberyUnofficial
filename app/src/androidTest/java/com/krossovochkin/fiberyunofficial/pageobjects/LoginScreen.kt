package com.krossovochkin.fiberyunofficial.pageobjects

import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText

object LoginScreen {

    val accountTextField: SemanticsMatcher = hasText("Account name") and hasSetTextAction()
    val tokenTextField: SemanticsMatcher = hasText("Token") and hasSetTextAction()
    val signInButton: SemanticsMatcher = hasText("Sign in") and hasClickAction()
}
