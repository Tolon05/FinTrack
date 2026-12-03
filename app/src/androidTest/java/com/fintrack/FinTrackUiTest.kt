package com.fintrack

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
@HiltAndroidTest
class FinTrackUiTest {
    @get:Rule(order = 0) val hilt = HiltAndroidRule(this)
    @get:Rule(order = 1) val compose = createAndroidComposeRule<MainActivity>()

    private fun await(matcher: SemanticsMatcher) = compose.waitUntilAtLeastOneExists(matcher, 5_000)

    @Test fun opensTransactionsFromDashboard() {
        compose.onNodeWithTag("tab_transactions").performClick()
        await(hasText("Поиск по названию"))
        compose.onNodeWithText("Поиск по названию").assertIsDisplayed()
    }

    @Test fun createsExpenseAndShowsIt() {
        await(hasTestTag("add_expense"))
        compose.onNodeWithTag("add_expense").performClick()
        compose.onNodeWithTag("title").performTextInput("Тестовый обед")
        compose.onNodeWithTag("amount").performTextInput("250")
        compose.onNodeWithText("Категория: не выбрана").performScrollTo().performClick()
        await(hasText("Еда"))
        compose.onNodeWithText("Еда").performClick()
        compose.onNodeWithTag("save").performScrollTo().performClick()
        await(hasTestTag("add_expense"))
        compose.onNodeWithTag("tab_transactions").performClick()
        await(hasText("Тестовый обед"))
        compose.onNodeWithText("Тестовый обед").assertIsDisplayed()
    }

    @Test fun changesThemeInSettings() {
        compose.onNodeWithTag("tab_settings").performClick()
        await(hasTestTag("theme_DARK"))
        compose.onNodeWithTag("theme_DARK").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("theme_DARK") and isSelected(), 5_000)
        compose.onNodeWithTag("theme_DARK").assertIsSelected()
    }
}
