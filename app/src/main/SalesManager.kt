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

    private val database = DatabaseManager(context)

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

    private fun currentDate(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())
    }

    private fun currentDateTime(): String {
        return SimpleDateFormat(
            "yyyy-MM-dd HH:mm:ss",
            Locale.getDefault()
        ).format(Date())
    }

    private fun loadSales(): JSONArray {
        return try {
            JSONArray(prefs.getString(SALES_KEY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveSales(sales: JSONArray) {
        prefs.edit()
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
            return SaleResult(false, "Número de telefone inválido.")
        }

        if (amount <= 0 || amount.isNaN() || amount.isInfinite()) {
            return SaleResult(false, "Valor de venda inválido.")
        }

        if (mb.isEmpty()) {
            return SaleResult(false, "Quantidade de megabytes inválida.")
        }

        val saleId = UUID.randomUUID().toString()

        val sale = JSONObject().apply {
            put("id", saleId)
            put("numero", phone)
            put("valor", amount)
            put("mb", mb)
            put("data", currentDate())
            put("hora", currentDateTime())
            put("status", STATUS_PENDING)
        }

        val sales = loadSales()
        sales.put(sale)

        if (!saveSales(sales)) {
            return SaleResult(false, "Não foi possível guardar a venda.")
        }

        return SaleResult(
            true,
            "Venda registada com sucesso.",
            saleId
        )
    }

    fun getAllSales(): List<JSONObject> {
        val sales = loadSales()
        val result = mutableListOf<JSONObject>()

        for (i in 0 until sales.length()) {
            result.add(sales.getJSONObject(i))
        }

        return result
    }

    fun getSaleById(id: String): JSONObject? {
        return getAllSales().firstOrNull {
            it.optString("id") == id
        }
    }

    fun getSalesByDate(date: String): List<JSONObject> {
        return getAllSales().filter {
            it.optString("data") == date
        }
    }

    fun getTodaySales(): List<JSONObject> {
        return getSalesByDate(currentDate())
    }

    @Synchronized
    fun markAsCompleted(id: String): Boolean {
        return updateStatus(id, STATUS_COMPLETED)
    }

    @Synchronized
    fun markAsCancelled(id: String): Boolean {
        return updateStatus(id, STATUS_CANCELLED)
    }

    @Synchronized
    private fun updateStatus(
        id: String,
        newStatus: String
    ): Boolean {

        val sales = loadSales()
        var found = false

        for (i in 0 until sales.length()) {
            val sale = sales.getJSONObject(i)

            if (sale.optString("id") == id) {

                if (sale.optString("status") != STATUS_PENDING) {
                    return false
                }

                sale.put("status", newStatus)
                sale.put("updatedAt", currentDateTime())

                found = true
                break
            }
        }

        if (!found) return false

        return saveSales(sales)
    }

    fun getSummary(date: String = currentDate()): SalesSummary {

        val sales = getSalesByDate(date)

        val completed = sales.filter {
            it.optString("status") == STATUS_COMPLETED
        }

        val pending = sales.count {
            it.optString("status") == STATUS_PENDING
        }

        val cancelled = sales.count {
            it.optString("status") == STATUS_CANCELLED
        }

        val total = completed.sumOf {
            it.optDouble("valor", 0.0)
        }

        return SalesSummary(
            totalSales = total,
            totalTransactions = sales.size,
            completedSales = completed.size,
            pendingSales = pending,
            cancelledSales = cancelled
        )
    }

    fun getTotalRevenue(): Double {
        return getAllSales()
            .filter {
                it.optString("status") == STATUS_COMPLETED
            }
            .sumOf {
                it.optDouble("valor", 0.0)
            }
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
            val sale = old.getJSONObject(i)

            if (sale.optString("id") == id) {
                found = true
            } else {
                updated.put(sale)
            }
        }

        if (!found) return false

        return saveSales(updated)
    }

    fun getDailyRevenue(date: String): Double {
        return getSalesByDate(date)
            .filter {
                it.optString("status") == STATUS_COMPLETED
            }
            .sumOf {
                it.optDouble("valor", 0.0)
            }
    }

    fun getPendingSales(): List<JSONObject> {
        return getAllSales().filter {
            it.optString("status") == STATUS_PENDING
        }
    }

    fun getCompletedSales(): List<JSONObject> {
        return getAllSales().filter {
            it.optString("status") == STATUS_COMPLETED
        }
    }
}fun registerConfirmedSale(sale: JSONObject): Boolean {
    val sales = loadSales()

    val id = sale.optString("id")

    if (id.isBlank() || getSaleById(id) != null) {
        return false
    }

    sales.put(sale)
    return saveSales(sales)
}
