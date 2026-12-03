package com.fintrack.presentation.navigation

import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.fintrack.domain.model.TransactionType
import com.fintrack.presentation.screens.add_transaction.EditTransactionScreen
import com.fintrack.presentation.screens.analytics.AnalyticsScreen
import com.fintrack.presentation.screens.budgets.BudgetsScreen
import com.fintrack.presentation.screens.categories.CategoriesScreen
import com.fintrack.presentation.screens.dashboard.DashboardScreen
import com.fintrack.presentation.screens.settings.SettingsScreen
import com.fintrack.presentation.screens.transaction_details.TransactionDetailsScreen
import com.fintrack.presentation.screens.transactions.TransactionsScreen

object Routes {
    const val DASHBOARD = "dashboard"
    const val TRANSACTIONS = "transactions"
    const val BUDGETS = "budgets"
    const val ANALYTICS = "analytics"
    const val SETTINGS = "settings"
    const val CATEGORIES = "categories"
    const val DETAILS = "transactions/{transactionId}"
    const val EDIT = "edit?id={id}&type={type}"
    fun details(id: Long) = "transactions/$id"
    fun add(type: TransactionType? = null) = "edit?id=0&type=${type?.name.orEmpty()}"
    fun edit(id: Long) = "edit?id=$id&type="
}

private val tabs = listOf(
    Triple(Routes.DASHBOARD, "Главная", Icons.Filled.Home),
    Triple(Routes.TRANSACTIONS, "Транзакции", Icons.AutoMirrored.Filled.List),
    Triple(Routes.BUDGETS, "Бюджеты", Icons.Filled.AccountBalanceWallet),
    Triple(Routes.ANALYTICS, "Аналитика", Icons.Filled.PieChart),
    Triple(Routes.SETTINGS, "Настройки", Icons.Filled.Settings),
)

@Composable
fun FinTrackNavigation() {
    val nav = rememberNavController()
    val current = nav.currentBackStackEntryAsState().value?.destination?.route

    fun openTab(route: String) = nav.navigate(route) {
        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }

    Scaffold(
        bottomBar = {
            if (tabs.any { it.first == current }) {
                NavigationBar {
                    tabs.forEach { (route, label, icon) ->
                        NavigationBarItem(
                            selected = current == route,
                            onClick = { openTab(route) },
                            icon = { Icon(icon, null) },
                            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("tab_$route"),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(nav, Routes.DASHBOARD, Modifier.padding(padding).consumeWindowInsets(padding)) {
            composable(Routes.DASHBOARD) {
                DashboardScreen(
                    onAdd = { nav.navigate(Routes.add(it)) },
                    onOpen = { nav.navigate(Routes.details(it)) },
                )
            }
            composable(Routes.TRANSACTIONS) {
                TransactionsScreen(
                    onAdd = { nav.navigate(Routes.add()) },
                    onOpen = { nav.navigate(Routes.details(it)) },
                )
            }
            composable(Routes.BUDGETS) { BudgetsScreen() }
            composable(Routes.ANALYTICS) { AnalyticsScreen() }
            composable(Routes.SETTINGS) { SettingsScreen(onCategories = { nav.navigate(Routes.CATEGORIES) }) }
            composable(Routes.CATEGORIES) { CategoriesScreen(onBack = { nav.popBackStack() }) }
            composable(Routes.DETAILS, listOf(navArgument("transactionId") { type = NavType.LongType })) {
                TransactionDetailsScreen(onBack = { nav.popBackStack() }, onEdit = { nav.navigate(Routes.edit(it)) })
            }
            composable(
                Routes.EDIT,
                listOf(
                    navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                    navArgument("type") { type = NavType.StringType; defaultValue = "" },
                ),
            ) { EditTransactionScreen(onBack = { nav.popBackStack() }) }
        }
    }
}
