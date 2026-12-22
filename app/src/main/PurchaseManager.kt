package mz.cipnet.ultra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PurchaseRecord(
    val id: String,
    val supplier: String,
    val amount: Double,
    val megabytes: Long,
    val note: String,
    val timestamp: Long
)

class PurchaseManager(context: Context) {

    private val prefs = context.getSharedPreferences(
        "CIP_NET_PURCHASE_MANAGER",
        Context.MODE_PRIVATE
    )

    private val key = "purchase_records"

    private fun loadPurchases(): JSONArray {
        return try {
            JSONArray(prefs.getString(key, "[]"))
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun savePurchases(data: JSONArray): Boolean {
        return prefs.edit()
            .putString(key, data.toString())
            .commit()
    }

    fun registerPurchase(
        supplier: String,
        amount: Double,
        megabytes: Long,
        note: String = ""
    ): Boolean {

        if (amount <= 0 || megabytes <= 0) return false

        val purchase = JSONObject().apply {
            put("id", UUID.randomUUID().toString())
            put("supplier", supplier)
            put("amount", amount)
            put("megabytes", megabytes)
            put("note", note)
            put("timestamp", System.currentTimeMillis())
        }

        val purchases = loadPurchases()
        purchases.put(purchase)

        return savePurchases(purchases)
    }

    fun getAllPurchases(): List<PurchaseRecord> {
        val purchases = loadPurchases()
        val result = mutableListOf<PurchaseRecord>()

        for (i in 0 until purchases.length()) {
            val item = purchases.optJSONObject(i) ?: continue

            result.add(
                PurchaseRecord(
                    id = item.optString("id"),
                    supplier = item.optString("supplier"),
                    amount = item.optDouble("amount"),
                    megabytes = item.optLong("megabytes"),
                    note = item.optString("note"),
                    timestamp = item.optLong("timestamp")
                )
            )
        }

        return result.sortedByDescending { it.timestamp }
    }

    fun getTodayPurchases(): List<PurchaseRecord> {
        val today = SimpleDateFormat(
            "yyyyMMdd",
            Locale.getDefault()
        ).format(Date())

        return getAllPurchases().filter {
            SimpleDateFormat(
                "yyyyMMdd",
                Locale.getDefault()
            ).format(Date(it.timestamp)) == today
        }
    }

    fun getTotalPurchasedToday(): Double {
        return getTodayPurchases().sumOf { it.amount }
    }

    fun getTotalMegabytesPurchasedToday(): Long {
        return getTodayPurchases().sumOf { it.megabytes }
    }

    fun getTotalPurchased(): Double {
        return getAllPurchases().sumOf { it.amount }
    }

    fun getTotalMegabytesPurchased(): Long {
        return getAllPurchases().sumOf { it.megabytes }
    }

    fun deletePurchase(id: String): Boolean {
        val purchases = loadPurchases()
        val updated = JSONArray()
        var found = false

        for (i in 0 until purchases.length()) {
            val item = purchases.optJSONObject(i) ?: continue

            if (item.optString("id") == id) {
                found = true
            } else {
                updated.put(item)
            }
        }

        return if (found) savePurchases(updated) else false
    }

    fun clearPurchases(): Boolean {
        return savePurchases(JSONArray())
    }
}
