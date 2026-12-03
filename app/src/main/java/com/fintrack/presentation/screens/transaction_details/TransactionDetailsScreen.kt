
package com.fintrack.presentation.screens.transaction_details

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.TransactionType
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.TransactionDetailsViewModel
import com.fintrack.utils.Money

@Composable
fun TransactionDetailsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    viewModel: TransactionDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    var confirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Назад")
        }

        StateContent(
            state,
            { viewModel.retry.value++ },
            "Операция не найдена"
        ) { data ->

            // Проверяем, существует ли транзакция
            val t = data?.transaction ?: return@StateContent

            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryBadge(data.category)

                Text(
                    text = t.title,
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = Money.format(t.amountMinor, t.currencyCode),
                    style = MaterialTheme.typography.headlineMedium
                )

                Text(
                    "Тип: " + if (t.type == TransactionType.INCOME) {
                        "доход"
                    } else {
                        "расход"
                    }
                )

                Text("Категория: ${data.category?.name.orEmpty()}")

                Text("Дата: ${formatDateTime(t.transactionDate)}")

                Text("Описание: ${t.description ?: "—"}")

                Text("Создано: ${formatDateTime(t.createdAt)}")

                Text("Номер записи: ${t.id}")

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onEdit(t.id) }
                    ) {
                        Text("Изменить")
                    }

                    OutlinedButton(
                        onClick = { confirm = true }
                    ) {
                        Text("Удалить")
                    }
                }
            }
        }
    }

    if (confirm) {
        ConfirmDialog(
            "Удалить операцию?",
            { confirm = false }
        ) {
            viewModel.delete(onBack)
        }
    }
}
