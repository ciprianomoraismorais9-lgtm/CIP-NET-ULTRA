package mz.cipnet.ultra

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class QueueResult(
    val success: Boolean,
    val message: String,
    val operationId: String? = null
)

data class QueueStatus(
    val pending: Int,
    val processing: Int,
    val completed: Int,
    val failed: Int,
    val total: Int
)

class QueueManager(context: Context) {

    private val prefs = context.getSharedPreferences(
        "CIP_NET_ULTRA_QUEUE",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val QUEUE_KEY = "operations"

        const val PENDING = "PENDING"
        const val PROCESSING = "PROCESSING"
        const val COMPLETED = "COMPLETED"
        const val FAILED = "FAILED"
    }

    private fun load(): JSONArray {
        return try {
            JSONArray(prefs.getString(QUEUE_KEY, "[]"))
        } catch (_: Exception) {
            JSONArray()
        }
    }

    private fun save(data: JSONArray): Boolean {
        return prefs.edit()
            .putString(QUEUE_KEY, data.toString())
            .commit()
    }

    private fun timestamp(): Long = System.currentTimeMillis()

    @Synchronized
    fun addOperation(
        phone: String,
        amount: Double,
        megabytes: String
    ): QueueResult {

        val number = phone.trim()
        val mb = megabytes.trim()

        if (!number.matches(Regex("^\\+?[0-9]{9,15}$"))) {
            return QueueResult(false, "Número inválido.")
        }

        if (amount <= 0 || amount.isNaN() || amount.isInfinite()) {
            return QueueResult(false, "Valor inválido.")
        }

        if (mb.isBlank()) {
            return QueueResult(false, "Quantidade de MB inválida.")
        }

        val queue = load()

        val duplicate = (0 until queue.length()).any { index ->
            val item = queue.getJSONObject(index)

            item.optString("phone") == number &&
            item.optString("status") in listOf(PENDING, PROCESSING)
        }

        if (duplicate) {
            return QueueResult(
                false,
                "Este cliente já possui uma transferência pendente."
            )
        }

        val id = UUID.randomUUID().toString()

        val operation = JSONObject().apply {
            put("id", id)
            put("phone", number)
            put("amount", amount)
            put("megabytes", mb)
            put("status", PENDING)
            put("attempts", 0)
            put("createdAt", timestamp())
            put("updatedAt", timestamp())
            put("error", "")
        }

        queue.put(operation)

        return if (save(queue)) {
            QueueResult(true, "Pedido adicionado à fila.", id)
        } else {
            QueueResult(false, "Erro ao guardar pedido.")
        }
    }

    fun getAll(): List<JSONObject> {
        val queue = load()
        val result = mutableListOf<JSONObject>()

        for (i in 0 until queue.length()) {
            result.add(queue.getJSONObject(i))
        }

        return result.sortedBy {
            it.optLong("createdAt")
        }
    }

    fun getPending(): List<JSONObject> {
        return getAll().filter {
            it.optString("status") == PENDING
        }
    }

    fun getNext(): JSONObject? {
        return getPending().firstOrNull()
    }

    @Synchronized
    fun markProcessing(id: String): Boolean {
        return update(id) { item ->

            if (item.optString("status") != PENDING) {
                return@update false
            }

            item.put("status", PROCESSING)
            item.put(
                "attempts",
                item.optInt("attempts") + 1
            )

            true
        }
    }

    @Synchronized
    fun markCompleted(
        id: String,
        confirmationReference: String
    ): Boolean {

        if (confirmationReference.isBlank()) {
            return false
        }

        return update(id) { item ->

            if (item.optString("status") != PROCESSING) {
                return@update false
            }

            item.put("status", COMPLETED)
            item.put("confirmation", confirmationReference)

            true
        }
    }

    @Synchronized
    fun markFailed(
        id: String,
        reason: String
    ): Boolean {

        return update(id) { item ->

            if (item.optString("status") != PROCESSING) {
                return@update false
            }

            item.put("status", FAILED)
            item.put("error", reason)
            true
        }
    }

    @Synchronized
    fun retry(id: String): Boolean {
        return update(id) { item ->

            if (item.optString("status") != FAILED) {
                return@update false
            }

            item.put("status", PENDING)
            item.put("error", "")
            true
        }
    }

    @Synchronized
    fun cancel(id: String): Boolean {
        return update(id) { item ->

            if (item.optString("status") !in listOf(PENDING, FAILED)) {
                return@update false
            }

            item.put("status", "CANCELLED")
            true
        }
    }

    @Synchronized
    fun recoverInterruptedOperations(): Int {

        val queue = load()
        var recovered = 0

        for (i in 0 until queue.length()) {
            val item = queue.getJSONObject(i)

            if (item.optString("status") == PROCESSING) {
                item.put("status", PENDING)
                item.put("error", "Processamento interrompido.")
                item.put("updatedAt", timestamp())
                recovered++
            }
        }

        if (recovered > 0) {
            save(queue)
        }

        return recovered
    }

    fun getStatus(): QueueStatus {

        val items = getAll()

        return QueueStatus(
            pending = items.count { it.optString("status") == PENDING },
            processing = items.count { it.optString("status") == PROCESSING },
            completed = items.count { it.optString("status") == COMPLETED },
            failed = items.count { it.optString("status") == FAILED },
            total = items.size
        )
    }

    fun findById(id: String): JSONObject? {
        return getAll().firstOrNull {
            it.optString("id") == id
        }
    }

    fun clearCompleted(): Boolean {

        val queue = load()
        val updated = JSONArray()

        for (i in 0 until queue.length()) {
            val item = queue.getJSONObject(i)

            if (item.optString("status") != COMPLETED) {
                updated.put(item)
            }
        }

        return save(updated)
    }

    @Synchronized
    private fun update(
        id: String,
        action: (JSONObject) -> Boolean
    ): Boolean {

        val queue = load()

        for (i in 0 until queue.length()) {
            val item = queue.getJSONObject(i)

            if (item.optString("id") == id) {

                if (!action(item)) {
                    return false
                }

                item.put("updatedAt", timestamp())

                return save(queue)
            }
        }

        return false
    }
}
