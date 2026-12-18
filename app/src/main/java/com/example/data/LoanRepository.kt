package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class LoanRepository(private val dao: TransactionDao) {

    val allTransactionsAsc: Flow<List<LoanTransaction>> =
        dao.getAllTransactionsAsc().map { sortChronologically(it) }
    val allTransactionsDesc: Flow<List<LoanTransaction>> =
        dao.getAllTransactionsAsc().map { sortChronologically(it).reversed() }

    companion object {
        fun dateSortKey(dateStr: String): Int {
            val trimmed = dateStr.trim()
            val formats = listOf("dd MMM yyyy", "d MMM yyyy", "yyyy-MM-dd", "MMM dd, yyyy")
            for (pattern in formats) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
                    val parsed = sdf.parse(trimmed) ?: continue
                    val cal = Calendar.getInstance().apply { time = parsed }
                    return cal.get(Calendar.YEAR) * 10000 +
                        (cal.get(Calendar.MONTH) + 1) * 100 +
                        cal.get(Calendar.DAY_OF_MONTH)
                } catch (_: Exception) {
                    // Try next format
                }
            }
            return Int.MAX_VALUE
        }

        private fun sameDayTypeOrder(type: TransactionType): Int = when (type) {
            TransactionType.OPENING_BALANCE -> 0
            TransactionType.BALANCE_UPDATE -> 1
            TransactionType.PAYMENT -> 2
            TransactionType.BANK_TRANSFER -> 3
            TransactionType.BANK_DEDUCTION -> 4
            TransactionType.INTEREST_CHARGED -> 5
        }

        fun sortChronologically(list: List<LoanTransaction>): List<LoanTransaction> {
            return list.sortedWith(
                compareBy<LoanTransaction>(
                    { dateSortKey(it.date) },
                    { sameDayTypeOrder(it.type) },
                    { it.id }
                )
            )
        }
    }

    suspend fun insertTransaction(transaction: LoanTransaction): Long {
        return dao.insert(transaction)
    }

    suspend fun updateTransaction(transaction: LoanTransaction) {
        dao.update(transaction)
    }

    suspend fun deleteTransaction(transaction: LoanTransaction) {
        dao.delete(transaction)
        recalculateBalances()
    }

    suspend fun deleteTransactionById(id: Long) {
        dao.deleteById(id)
        recalculateBalances()
    }

    suspend fun recalculateBalances() {
        val list = sortChronologically(dao.getAllList())
        if (list.isEmpty()) return

        var runningBalance = list.first().resultingBalance
        val updatedList = mutableListOf<LoanTransaction>()

        for (i in list.indices) {
            val tx = list[i]
            if (i == 0) {
                runningBalance = tx.resultingBalance
            } else {
                runningBalance = when (tx.type) {
                    TransactionType.PAYMENT -> kotlin.math.max(0.0, runningBalance - tx.amount)
                    TransactionType.INTEREST_CHARGED -> runningBalance + tx.amount
                    TransactionType.BANK_TRANSFER -> runningBalance + tx.amount
                    TransactionType.BANK_DEDUCTION -> kotlin.math.max(0.0, runningBalance - tx.amount)
                    TransactionType.OPENING_BALANCE -> tx.amount
                    TransactionType.BALANCE_UPDATE -> tx.amount
                }
                if (tx.resultingBalance != runningBalance) {
                    updatedList.add(tx.copy(resultingBalance = runningBalance))
                }
            }
        }
        if (updatedList.isNotEmpty()) {
            dao.updateAll(updatedList)
        }
    }

    suspend fun resetToDefault() {
        dao.deleteAll()
        dao.insertAll(SampleData.initialTransactions)
    }

    suspend fun ensurePopulated() {
        if (dao.getCount() == 0) {
            dao.insertAll(SampleData.initialTransactions)
        } else {
            val list = dao.getAllList()
            val toUpdate = mutableListOf<LoanTransaction>()
            for (tx in list) {
                if (tx.date.contains("2024") || tx.note.contains("2024")) {
                    toUpdate.add(
                        tx.copy(
                            date = tx.date.replace("2024", "2026"),
                            note = tx.note.replace("2024", "2026")
                        )
                    )
                }
            }
            if (toUpdate.isNotEmpty()) {
                dao.updateAll(toUpdate)
            }

            // Ensure all shared Sep-Nov 2026 entries exist on upgraded installs
            val currentList = if (toUpdate.isNotEmpty()) dao.getAllList() else list
            val missingShared = SampleData.initialTransactions.drop(8).filter { target ->
                val monthToken = target.date.split(" ").getOrNull(1) ?: ""
                when (target.type) {
                    TransactionType.INTEREST_CHARGED -> currentList.none {
                        it.type == TransactionType.INTEREST_CHARGED &&
                            it.date.contains(monthToken, ignoreCase = true) &&
                            it.date.contains("2026")
                    }
                    TransactionType.PAYMENT -> currentList.none {
                        it.type == TransactionType.PAYMENT &&
                            it.date.contains(monthToken, ignoreCase = true) &&
                            it.date.contains("2026") &&
                            kotlin.math.abs(it.amount - target.amount) < 1.0
                    }
                    TransactionType.BANK_TRANSFER, TransactionType.BANK_DEDUCTION -> currentList.none {
                        it.type == target.type &&
                            it.date.equals(target.date, ignoreCase = true) &&
                            kotlin.math.abs(it.amount - target.amount) < 1.0
                    }
                    else -> false
                }
            }
            if (missingShared.isNotEmpty()) {
                dao.insertAll(missingShared.map { it.copy(id = 0) })
                recalculateBalances()
            }

            // Fix stale Nov 2026 interest (₹6,229) from older version -> ₹7,297
            val afterInsertList = if (missingShared.isNotEmpty()) dao.getAllList() else currentList
            val staleNovInterest = afterInsertList.firstOrNull {
                it.type == TransactionType.INTEREST_CHARGED &&
                    it.date.contains("Nov", ignoreCase = true) &&
                    it.date.contains("2026") &&
                    kotlin.math.abs(it.amount - 6229.0) < 2.0
            }
            if (staleNovInterest != null) {
                dao.update(
                    staleNovInterest.copy(
                        amount = 7297.0,
                        note = "November Month-End Interest charged (7.6% p.a., incl. 4 days at ₹20,52,630)"
                    )
                )
                recalculateBalances()
            }
        }
    }
}
