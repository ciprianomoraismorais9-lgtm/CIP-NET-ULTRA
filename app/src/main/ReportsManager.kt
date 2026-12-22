package mz.cipnet.ultra

import org.json.JSONObject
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

        val today = dateFormat("yyyy-MM-dd").format(Date())

        val sales = salesManager.getAllSales().filter {
            it.optString("data") == today &&
            it.optString("status") == "COMPLETED"
        }

        val purchases = purchaseManager.getTodayPurchases()

        val sold = sales.sumOf {
            it.optDouble("valor", 0.0)
        }

        val bought = purchases.sumOf {
            it.amount
        }

        return FinancialReport(
            totalVendido = sold,
            totalComprado = bought,
            lucroEstimado = sold - bought,
            vendasConcluidas = sales.size,
            megabytesVendidos = sales.sumOf {
                parseMegabytes(it.optString("mb"))
            },
            megabytesComprados = purchases.sumOf {
                it.megabytes
            }
        )
    }

    fun getMonthlySales(): Double {
        val month = dateFormat("yyyy-MM").format(Date())

        return salesManager.getAllSales()
            .filter {
                it.optString("data").startsWith(month) &&
                it.optString("status") == "COMPLETED"
            }
            .sumOf {
                it.optDouble("valor", 0.0)
            }
    }

    fun getMonthlyPurchases(): Double {
        val month = dateFormat("yyyy-MM").format(Date())

        return purchaseManager.getAllPurchases()
            .filter {
                dateFormat("yyyy-MM").format(Date(it.timestamp)) == month
            }
            .sumOf {
                it.amount
            }
    }

    private fun parseMegabytes(value: String): Long {
        val text = value.trim().uppercase(Locale.ROOT)
        val number = Regex("[0-9]+(?:[.,][0-9]+)?")
            .find(text)?.value
            ?.replace(",", ".")
            ?.toDoubleOrNull() ?: return 0L

        return when {
            text.contains("GB") -> (number * 1024).toLong()
            text.contains("MB") -> number.toLong()
            else -> number.toLong()
        }
    }

    private fun dateFormat(pattern: String): SimpleDateFormat {
        return SimpleDateFormat(pattern, Locale.getDefault())
    }
}
