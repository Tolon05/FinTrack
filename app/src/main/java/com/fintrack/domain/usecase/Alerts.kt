package com.fintrack.domain.usecase

import javax.inject.Inject

data class ThresholdAlert(val progress: BudgetProgress, val threshold: Int, val key: String)

class FindBudgetAlertsUseCase @Inject constructor() {
    /**
     * Returns at most one alert per budget (the highest new threshold) and every key
     * that must be remembered so the same threshold is never reported twice.
     */
    operator fun invoke(list: List<BudgetProgress>, sent: Set<String>): Pair<List<ThresholdAlert>, Set<String>> {
        val alerts = mutableListOf<ThresholdAlert>()
        val remember = mutableSetOf<String>()
        for (p in list) {
            val reached = listOf(80, 100).filter { p.percent >= it }
            val keys = reached.associateWith { "${p.budget.id}:${p.budget.year}-${p.budget.month}:${p.budget.createdAt}:$it" }
            val fresh = reached.filter { keys.getValue(it) !in sent }
            fresh.maxOrNull()?.let { alerts += ThresholdAlert(p, it, keys.getValue(it)) }
            remember += keys.values
        }
        return alerts to remember
    }
}
