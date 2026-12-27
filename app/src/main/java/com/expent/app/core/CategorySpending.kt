package com.expent.app.core

import com.expent.app.core.util.DateUtil
import com.expent.app.data.local.dao.TransactionWithCategory
import com.expent.app.data.local.entity.TransactionType
import java.time.LocalDate
import java.time.ZoneId

/** One row of the monthly breakdown: a category and its total spent. */
data class CategorySpending(
    val categoryId: Long?,
    val name: String?,
    val iconName: String?,
    val colorArgb: Long,
    val amountCents: Long,
    /** Optional monthly spending limit; null means no budget. */
    val budgetCents: Long? = null
)

/** Groups expenses by category, summing amounts and sorting by total descending. */
fun List<TransactionWithCategory>.spendingByCategory(): List<CategorySpending> =
    filter { it.transaction.type == TransactionType.EXPENSE }
        .groupBy { it.transaction.categoryId }
        .map { (categoryId, items) ->
            CategorySpending(
                categoryId = categoryId,
                name = items.firstNotNullOfOrNull { it.categoryName },
                iconName = items.firstNotNullOfOrNull { it.categoryIconName },
                colorArgb = items.firstNotNullOfOrNull { it.categoryColorArgb } ?: 0xFF9E9E9E,
                amountCents = items.sumOf { it.transaction.amountCents }
            )
        }
        .sortedByDescending { it.amountCents }

/** Attaches each category's monthly budget to its breakdown row. */
fun List<CategorySpending>.withBudgets(budgetByCategoryId: Map<Long, Long?>): List<CategorySpending> =
    map { it.copy(budgetCents = it.categoryId?.let { id -> budgetByCategoryId[id] }) }

/** One day's total expense for the daily spending bar chart. */
data class DailySpending(
    val day: Int,
    val label: String,
    val amountCents: Long
)

/** Groups expenses by day of month, summing amounts. Days with no spending report 0. */
fun List<TransactionWithCategory>.dailySpending(daysInMonth: Int): List<DailySpending> {
    val byDay = filter { it.transaction.type == TransactionType.EXPENSE }
        .groupBy {
            LocalDate.ofInstant(
                java.time.Instant.ofEpochMilli(it.transaction.timestamp),
                ZoneId.systemDefault()
            ).dayOfMonth
        }
        .mapValues { (_, items) -> items.sumOf { it.transaction.amountCents } }

    return (1..daysInMonth).map { day ->
        DailySpending(
            day = day,
            label = if (day == 10 || day == 20 || day == 30) day.toString() else "",
            amountCents = byDay[day] ?: 0
        )
    }
}
