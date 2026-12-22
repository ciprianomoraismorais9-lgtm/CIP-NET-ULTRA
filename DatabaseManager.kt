package mz.cipnet.ultra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class DatabaseManager(context: Context) {

    private val prefs = context.getSharedPreferences(
        "CIP_NET_ULTRA_DATABASE",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val SALES = "sales"
        private const val PURCHASES = "purchases"
        private const val CLIENTS = "clients"
        private const val PRICES = "prices"
        private const val QUEUE = "queue"
        private const val HISTORY = "history"
        private const val SIM_DATA = "sim_data"
    }

    // VENDAS

    fun saveSale(sale: JSONObject) {
        val data = getSales()
        data.put(sale)
        saveArray(SALES, data)
    }

    fun getSales(): JSONArray {
        return getArray(SALES)
    }

    // COMPRAS

    fun savePurchase(purchase: JSONObject) {
        val data = getPurchases()
        data.put(purchase)
        saveArray(PURCHASES, data)
    }

    fun getPurchases(): JSONArray {
        return getArray(PURCHASES)
    }

    // CLIENTES

    fun saveClient(client: JSONObject) {
        val data = getClients()
        data.put(client)
        saveArray(CLIENTS, data)
    }

    fun getClients(): JSONArray {
        return getArray(CLIENTS)
    }

    // PREÇOS

    fun savePrice(price: String, megabytes: String) {
        val prices = getPrices()
        prices.put(price, megabytes)
        prefs.edit().putString(PRICES, prices.toString()).apply()
    }

    fun getPrices(): JSONObject {
        return try {
            JSONObject(prefs.getString(PRICES, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
    }

    fun deletePrice(price: String) {
        val prices = getPrices()
        prices.remove(price)
        prefs.edit().putString(PRICES, prices.toString()).apply()
    }

    // FILA DE TRANSFERÊNCIAS

    fun addToQueue(operation: JSONObject) {
        val queue = getQueue()
        queue.put(operation)
        saveArray(QUEUE, queue)
    }

    fun getQueue(): JSONArray {
        return getArray(QUEUE)
    }

    fun removeFromQueue(index: Int) {
        val old = getQueue()
        val updated = JSONArray()

        for (i in 0 until old.length()) {
            if (i != index) {
                updated.put(old.getJSONObject(i))
            }
        }

        saveArray(QUEUE, updated)
    }

    // HISTÓRICO

    fun saveHistory(operation: JSONObject) {
        val history = getHistory()
        history.put(operation)
        saveArray(HISTORY, history)
    }

    fun getHistory(): JSONArray {
        return getArray(HISTORY)
    }

    // CARTÕES SIM

    fun saveSimCount(sim: Int, count: Int) {
        prefs.edit()
            .putInt("sim_${sim}_count", count)
            .apply()
    }

    fun getSimCount(sim: Int): Int {
        return prefs.getInt("sim_${sim}_count", 0)
    }

    fun resetSimCount(sim: Int) {
        saveSimCount(sim, 0)
    }

    fun saveActiveSim(sim: Int) {
        prefs.edit()
            .putInt("active_sim", sim)
            .apply()
    }

    fun getActiveSim(): Int {
        return prefs.getInt("active_sim", 1)
    }

    // OPERAÇÕES GERAIS

    private fun getArray(key: String): JSONArray {
        return try {
            JSONArray(prefs.getString(key, "[]") ?: "[]")
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun saveArray(key: String, data: JSONArray) {
        prefs.edit()
            .putString(key, data.toString())
            .apply()
    }

    fun clearDatabase() {
        prefs.edit().clear().apply()
    }
}
