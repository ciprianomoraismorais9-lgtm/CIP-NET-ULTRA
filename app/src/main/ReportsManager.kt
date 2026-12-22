package mz.cipnet.ultra

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class FinancialReport(
    val totalVendido: Double,
    val totalComprado: Double,
    val lucroEstimado: Double,
    val vendasConcluidas: Int,
    val megabytesVendidos: Long,
    val megabytesComprados: Long
)

class ReportsManager(
    private val salesManager: SalesManager,
    private val purchaseManager: PurchaseManager
) {

    fun getTodayReport(): FinancialReport {
        val today = SimpleDateFormat(
            "yyyyMMdd",
            Locale.getDefault()
        ).format(Date())

        val sales = salesManager.getAllSales().filter {
            formatDate(it.timestamp) == today &&
            it.status.equals("COMPLETED", ignoreCase = true)
        }

        val purchases = purchaseManager.getTodayPurchases()

        return FinancialReport(
            totalVendido = sales.sumOf { it.amount },
            totalComprado = purchases.sumOf { it.amount },
            lucroEstimado = sales.sumOf { it.amount } -
                    purchases.sumOf { it.amount },
            vendasConcluidas = sales.size,
            megabytesVendidos = sales.sumOf { it.megabytes },
            megabytesComprados = purchases.sumOf { it.megabytes }
        )
    }

    fun getMonthlySales(): Double {
        val month = SimpleDateFormat(
            "yyyyMM",
            Locale.getDefault()
        ).format(Date())

        return salesManager.getAllSales()
            .filter {
                formatMonth(it.timestamp) == month &&
                it.status.equals("COMPLETED", ignoreCase = true)
            }
            .sumOf { it.amount }
    }

    fun getMonthlyPurchases(): Double {
        val month = SimpleDateFormat(
            "yyyyMM",
            Locale.getDefault()
        ).format(Date())

        return purchaseManager.getAllPurchases()
            .filter {
                formatMonth(it.timestamp) == month
            }
            .sumOf { it.amount }
    }

    private fun formatDate(timestamp: Long): String {
        return SimpleDateFormat(
            "yyyyMMdd",
            Locale.getDefault()
        ).format(Date(timestamp))
    }

    private fun formatMonth(timestamp: Long): String {
        return SimpleDateFormat(
            "yyyyMM",
            Locale.getDefault()
        ).format(Date(timestamp))
    }
}
