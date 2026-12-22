package mz.cipnet.ultra

import android.content.Context
import org.json.JSONObject

data class PricePackage(
    val id: String,
    val price: Double,
    val megabytes: Long,
    val active: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

class PriceManager(context: Context) {

    private val prefs = context.getSharedPreferences(
        "CIP_NET_ULTRA_PRICES",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY = "packages"
    }

    private fun load(): JSONObject {
        return try {
            JSONObject(prefs.getString(KEY, "{}") ?: "{}")
        } catch (_: Exception) {
            JSONObject()
        }
    }

    private fun save(data: JSONObject): Boolean {
        return prefs.edit()
            .putString(KEY, data.toString())
            .commit()
    }

    @Synchronized
    fun addPackage(
        price: Double,
        megabytes: Long
    ): Boolean {

        if (price <= 0 || price.isNaN() || price.isInfinite()) return false
        if (megabytes <= 0) return false

        val data = load()

        val id = "PKG_${System.currentTimeMillis()}"

        val item = JSONObject().apply {
            put("id", id)
            put("price", price)
            put("megabytes", megabytes)
            put("active", true)
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }

        data.put(id, item)

        return save(data)
    }

    @Synchronized
    fun updatePackage(
        id: String,
        newPrice: Double,
        newMegabytes: Long
    ): Boolean {

        if (newPrice <= 0 || newPrice.isNaN() || newPrice.isInfinite()) return false
        if (newMegabytes <= 0) return false

        val data = load()
        val item = data.optJSONObject(id) ?: return false

        item.put("price", newPrice)
        item.put("megabytes", newMegabytes)
        item.put("updatedAt", System.currentTimeMillis())

        return save(data)
    }

    @Synchronized
    fun deletePackage(id: String): Boolean {

        val data = load()

        if (!data.has(id)) return false

        data.remove(id)

        return save(data)
    }

    @Synchronized
    fun setPackageActive(
        id: String,
        active: Boolean
    ): Boolean {

        val data = load()
        val item = data.optJSONObject(id) ?: return false

        item.put("active", active)
        item.put("updatedAt", System.currentTimeMillis())

        return save(data)
    }

    fun getAllPackages(): List<PricePackage> {

        val data = load()
        val result = mutableListOf<PricePackage>()

        val keys = data.keys()

        while (keys.hasNext()) {

            val key = keys.next()
            val item = data.optJSONObject(key) ?: continue

            result.add(
                PricePackage(
                    id = item.optString("id"),
                    price = item.optDouble("price"),
                    megabytes = item.optLong("megabytes"),
                    active = item.optBoolean("active"),
                    createdAt = item.optLong("createdAt"),
                    updatedAt = item.optLong("updatedAt")
                )
            )
        }

        return result.sortedBy { it.price }
    }

    fun getActivePackages(): List<PricePackage> {
        return getAllPackages().filter { it.active }
    }

    fun findByPrice(price: Double): PricePackage? {
        return getAllPackages().firstOrNull {
            it.price == price
        }
    }

    fun search(query: String): List<PricePackage> {

        val value = query.trim().toDoubleOrNull()
            ?: return emptyList()

        return getAllPackages().filter {
            it.price == value || it.megabytes.toDouble() == value
        }
    }

    fun getPackageCount(): Int {
        return getAllPackages().size
    }

    fun getTotalPackageValue(): Double {
        return getAllPackages()
            .filter { it.active }
            .sumOf { it.price }
    }

    fun exportPrices(): String {
        return load().toString(2)
    }

    @Synchronized
    fun importPrices(json: String): Boolean {

        return try {
            val imported = JSONObject(json)

            imported.keys().forEach { key ->
                val item = imported.getJSONObject(key)

                require(item.getDouble("price") > 0)
                require(item.getLong("megabytes") > 0)
            }

            save(imported)
        } catch (_: Exception) {
            false
        }
    }
}
