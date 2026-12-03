package com.fintrack.presentation.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

private fun Modifier.described(text: String) = semantics { contentDescription = text }

@Composable
fun PieChart(slices: List<Pair<Float, Color>>) {
    Canvas(Modifier.size(200.dp).described("Круговая диаграмма расходов по категориям")) {
        var start = -90f
        slices.forEach { (share, color) ->
            drawArc(color, start, share * 360f, useCenter = true)
            start += share * 360f
        }
    }
}

/** Two bars (income, expense) for every point. */
@Composable
fun BarChart(values: List<Pair<Long, Long>>, incomeColor: Color, expenseColor: Color) {
    val max = values.maxOfOrNull { maxOf(it.first, it.second) }?.coerceAtLeast(1) ?: 1
    Canvas(Modifier.fillMaxWidth().height(180.dp).described("Столбчатая диаграмма доходов и расходов")) {
        val group = size.width / values.size.coerceAtLeast(1)
        val bar = group * 0.4f
        values.forEachIndexed { i, (income, expense) ->
            listOf(income to incomeColor, expense to expenseColor).forEachIndexed { j, (value, color) ->
                val h = size.height * value / max
                drawRect(color, Offset(i * group + group * 0.1f + j * bar, size.height - h), Size(bar, h))
            }
        }
    }
}

@Composable
fun LineChart(values: List<Long>, color: Color) {
    val max = values.maxOrNull()?.coerceAtLeast(1) ?: 1
    Canvas(Modifier.fillMaxWidth().height(180.dp).padding(6.dp).described("Линейный график расходов")) {
        val step = if (values.size > 1) size.width / (values.size - 1) else 0f
        val points = values.mapIndexed { i, v -> Offset(i * step, size.height - size.height * v / max) }
        points.zipWithNext().forEach { (a, b) -> drawLine(color, a, b, strokeWidth = 3.dp.toPx()) }
        points.forEach { drawCircle(color, 3.dp.toPx(), it) }
        drawLine(Color.Gray, Offset(0f, size.height), Offset(size.width, size.height), Stroke.HairlineWidth)
    }
}
