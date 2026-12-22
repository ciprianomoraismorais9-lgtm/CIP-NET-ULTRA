package mz.cipnet.ultra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class SaleResult(
    val success: Boolean,
    val message: String,
    val saleId: String? = null
)

data class SalesSummary(
    val totalSales: Double,
    val totalTransactions: Int,
    val completedSales: Int,
    val pendingSales: Int,
    val cancelledSales: Int
)

class SalesManager(context: Context) {

    companion object {
        private const val SALES_KEY = "sales_manager_records"
        private const val STATUS_PENDING = "PENDING"
        private const val STATUS_COMPLETED = "COMPLETED"
        private const val STATUS_CANCELLED = "CANCELLED"
    }

    private val prefs = context.getSharedPreferences(
        "CIP_NET_SALES_MANAGER",
        Context.MODE_PRIVATE
    )

    private fun currentDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            .format(Date())

    private fun loadSales(): JSONArray {
        return try {
            JSONArray(prefs.getString(SALES_KEY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveSales(sales: JSONArray): Boolean {
        return prefs.edit()
            .putString(SALES_KEY, sales.toString())
            .commit()
    }

    @Synchronized
    fun registerSale(
        phoneNumber: String,
        amount: Double,
        megabytes: String
    ): SaleResult {

        val phone = phoneNumber.trim()
        val mb = megabytes.trim()

        if (!phone.matches(Regex("^\\+?[0-9]{9,15}$"))) {
            return SaleResult(false, "Número inválido.")
        }

        if (amount <= 0 || amount.isNaN() || amount.isInfinite()) {
            return SaleResult(false, "Valor inválido.")
        }

        if (mb.isEmpty()) {
            return SaleResult(false, "Megabytes inválidos.")
        }

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val sale = JSONObject().apply {
            put("id", id)
            put("numero", phone)
            put("valor", amount)
            put("mb", mb)
            put("data", currentDate())
            put("timestamp", now)
            put("status", STATUS_PENDING)
        }

        val sales = loadSales()
        sales.put(sale)

        if (!saveSales(sales)) {
            return SaleResult(false, "Erro ao guardar venda.")
        }

        return SaleResult(true, "Venda registada.", id)
    }

    fun getAllSales(): List<JSONObject> {
        val sales = loadSales()
        val result = mutableListOf<JSONObject>()

        for (i in 0 until sales.length()) {
            sales.optJSONObject(i)?.let { result.add(it) }
        }

        return result
    }

    fun getSaleById(id: String): JSONObject? {
        return getAllSales().firstOrNull {
            it.optString("id") == id
        }
    }

    @Synchronized
    fun registerConfirmedSale(sale: JSONObject): Boolean {
        val id = sale.optString("id")

        if (id.isBlank() || getSaleById(id) != null) {
            return false
        }

        val confirmed = JSONObject(sale.toString())
        confirmed.put("status", STATUS_COMPLETED)

        if (!confirmed.has("timestamp")) {
            confirmed.put("timestamp", System.currentTimeMillis())
        }

        val sales = loadSales()
        sales.put(confirmed)

        return saveSales(sales)
    }

    fun getSalesByDate(date: String): List<JSONObject> {
        return getAllSales().filter {
            it.optString("data") == date
        }
    }

    fun getTodaySales(): List<JSONObject> =
        getSalesByDate(currentDate())

    @Synchronized
    fun markAsCompleted(id: String): Boolean =
        updateStatus(id, STATUS_COMPLETED)

    @Synchronized
    fun markAsCancelled(id: String): Boolean =
        updateStatus(id, STATUS_CANCELLED)

    private fun updateStatus(id: String, status: String): Boolean {
        val sales = loadSales()
        var found = false

        for (i in 0 until sales.length()) {
            val sale = sales.optJSONObject(i) ?: continue

            if (sale.optString("id") == id) {
                if (sale.optString("status") != STATUS_PENDING) {
                    return false
                }

                sale.put("status", status)
                sale.put("updatedAt", System.currentTimeMillis())
                found = true
                break
            }
        }

        return found && saveSales(sales)
    }

    fun getSummary(date: String = currentDate()): SalesSummary {
        val sales = getSalesByDate(date)

        val completed = sales.filter {
            it.optString("status") == STATUS_COMPLETED
        }

        return SalesSummary(
            totalSales = completed.sumOf {
                it.optDouble("valor")
            },
            totalTransactions = sales.size,
            completedSales = completed.size,
            pendingSales = sales.count {
                it.optString("status") == STATUS_PENDING
            },
            cancelledSales = sales.count {
                it.optString("status") == STATUS_CANCELLED
            }
        )
    }

    fun getTotalRevenue(): Double =
        getCompletedSales().sumOf {
            it.optDouble("valor")
        }

    fun getDailyRevenue(date: String): Double =
        getSalesByDate(date)
            .filter { it.optString("status") == STATUS_COMPLETED }
            .sumOf { it.optDouble("valor") }

    fun getPendingSales(): List<JSONObject> =
        getAllSales().filter {
            it.optString("status") == STATUS_PENDING
        }

    fun getCompletedSales(): List<JSONObject> =
        getAllSales().filter {
            it.optString("status") == STATUS_COMPLETED
        }

    fun searchSales(query: String): List<JSONObject> {
        val search = query.trim().lowercase(Locale.ROOT)

        if (search.isEmpty()) return emptyList()

        return getAllSales().filter {
            it.optString("numero").lowercase(Locale.ROOT).contains(search) ||
            it.optString("id").lowercase(Locale.ROOT).contains(search)
        }
    }

    fun deleteSale(id: String): Boolean {
        val old = loadSales()
        val updated = JSONArray()
        var found = false

        for (i in 0 until old.length()) {
            val sale = old.optJSONObject(i) ?: continue

            if (sale.optString("id") == id) {
                found = true
            } else {
                updated.put(sale)
            }
        }

        return found && saveSales(updated)
    }
}
