package com.fintrack.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.fintrack.domain.model.*
import com.fintrack.domain.usecase.BudgetProgress
import com.fintrack.presentation.state.UiState
import com.fintrack.ui.theme.ExpenseColor
import com.fintrack.ui.theme.IncomeColor
import com.fintrack.utils.Money
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun <T> StateContent(
    state: UiState<T>,
    onRetry: () -> Unit,
    emptyText: String = "Пока нет данных",
    content: @Composable (T) -> Unit,
) {
    when (state) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        UiState.Empty -> Box(Modifier.fillMaxSize().padding(24.dp), Alignment.Center) { Text(emptyText) }
        is UiState.Error -> Column(
            Modifier.fillMaxSize(), Arrangement.Center, Alignment.CenterHorizontally,
        ) {
            Text(state.message)
            Spacer(Modifier.height(8.dp))
            Button(onClick = onRetry) { Text("Повторить") }
        }
        is UiState.Success -> content(state.data)
    }
}

val categoryIcons: Map<String, ImageVector> = mapOf(
    "food" to Icons.Filled.Restaurant, "transport" to Icons.Filled.DirectionsBus,
    "shopping" to Icons.Filled.ShoppingBag, "fun" to Icons.Filled.Movie,
    "health" to Icons.Filled.Favorite, "education" to Icons.Filled.School,
    "home" to Icons.Filled.Home, "utilities" to Icons.Filled.Bolt,
    "salary" to Icons.Filled.Payments, "work" to Icons.Filled.Work,
    "business" to Icons.Filled.Store, "invest" to Icons.AutoMirrored.Filled.TrendingUp,
    "other" to Icons.Filled.Category,
)

val categoryColors = listOf(
    "#E8710A", "#1A73E8", "#9334E6", "#D01884", "#D93025", "#12857F", "#188038", "#795548", "#B06000", "#5F6368",
)

fun parseColor(hex: String): Color =
    hex.removePrefix("#").toLongOrNull(16)?.let { Color(0xFF000000 or it) } ?: Color.Gray

@Composable
fun CategoryBadge(category: Category?) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(category?.let { parseColor(it.color) } ?: Color.Gray),
        Alignment.Center,
    ) {
        Icon(categoryIcons[category?.icon] ?: Icons.Filled.Category, category?.name, tint = Color.White)
    }
}

private val dateFormat = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")
fun formatDateTime(time: Long): String = dateFormat.format(Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault()))

@Composable
fun TransactionRow(t: Transaction, category: Category?, onClick: () -> Unit) {
    val income = t.type == TransactionType.INCOME
    ListItem(
        modifier = Modifier.clickable(onClick = onClick),
        leadingContent = { CategoryBadge(category) },
        headlineContent = { Text(t.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        supportingContent = { Text("${category?.name.orEmpty()} · ${formatDateTime(t.transactionDate)}") },
        trailingContent = {
            Text(
                (if (income) "+" else "−") + Money.format(t.amountMinor, t.currencyCode),
                color = if (income) IncomeColor else ExpenseColor,
            )
        },
    )
}

@Composable
fun BudgetBar(p: BudgetProgress, modifier: Modifier = Modifier) {
    val currency = p.budget.currencyCode
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LinearProgressIndicator(
            progress = { (p.percent / 100).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth(),
            color = if (p.percent >= 80) ExpenseColor else MaterialTheme.colorScheme.primary,
        )
        Text("Потрачено ${Money.format(p.spentMinor, currency)} из ${Money.format(p.budget.amountMinor, currency)} (${p.percent.toInt()}%)")
        Text("Осталось: ${Money.format(p.remainingMinor, currency)}")
        if (p.percent >= 100) Text("Лимит израсходован или превышен", color = ExpenseColor)
        else if (p.percent >= 80) Text("Вы приближаетесь к лимиту", color = ExpenseColor)
        SkippedWarning(p.skipped)
    }
}

@Composable
fun SkippedWarning(count: Int) {
    if (count > 0) {
        Text(
            "Не учтено операций: $count (нет курса валют). Обновите курсы в настройках.",
            color = MaterialTheme.colorScheme.error,
        )
    }
}

@Composable
fun Dropdown(label: String, value: String, options: List<Pair<String, () -> Unit>>, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }) { Text("$label: $value") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEach { (text, action) ->
                DropdownMenuItem(text = { Text(text) }, onClick = { action(); open = false })
            }
        }
    }
}
