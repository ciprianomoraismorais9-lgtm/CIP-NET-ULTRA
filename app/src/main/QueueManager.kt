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

    companion object {
        const val PENDING = "PENDING"
        const val PROCESSING = "PROCESSING"
        const val COMPLETED = "COMPLETED"
        const val FAILED = "FAILED"
        const val UNKNOWN = "UNKNOWN"
        const val CANCELLED = "CANCELLED"
    }

    private val prefs = context.getSharedPreferences(
        "CIP_NET_ULTRA_QUEUE",
        Context.MODE_PRIVATE
    )

    private val lock = Any()

    private fun readOperations(): JSONArray {
        val raw = prefs.getString("operations", "[]") ?: "[]"
        return try {
            JSONArray(raw)
        } catch (e: Exception) {
            JSONArray()
        }
    }

    private fun saveOperations(array: JSONArray): Boolean {
        return prefs.edit()
            .putString("operations", array.toString())
            .commit()
    }

    fun addOperation(
        phone: String,
        amount: Double,
        megabytes: String
    ): QueueResult = synchronized(lock) {

        val cleanPhone = phone.trim()

        if (cleanPhone.length < 9) {
            return@synchronized QueueResult(false, "Número inválido.")
        }

        if (amount <= 0) {
            return@synchronized QueueResult(false, "Valor inválido.")
        }

        if (megabytes.isBlank()) {
            return@synchronized QueueResult(false, "Quantidade de megabytes inválida.")
        }

        val operations = readOperations()

        for (i in 0 until operations.length()) {
            val item = operations.optJSONObject(i) ?: continue

            val samePhone = item.optString("phone") == cleanPhone
            val status = item.optString("status")

            if (samePhone && (
                status == PENDING ||
                status == PROCESSING ||
                status == UNKNOWN
            )) {
                return@synchronized QueueResult(
                    false,
                    "Este número já possui uma operação ativa."
                )
            }
        }

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()

        val operation = JSONObject().apply {
            put("id", id)
            put("phone", cleanPhone)
            put("amount", amount)
            put("megabytes", megabytes)
            put("status", PENDING)
            put("attempts", 0)
            put("createdAt", now)
            put("updatedAt", now)
            put("error", "")
            put("confirmationReference", "")
        }

        operations.put(operation)

        if (!saveOperations(operations)) {
            return@synchronized QueueResult(
                false,
                "Erro ao guardar operação."
            )
        }

        QueueResult(true, "Operação adicionada à fila.", id)
    }

    fun getAll(): List<JSONObject> = synchronized(lock) {
        val result = mutableListOf<JSONObject>()
        val operations = readOperations()

        for (i in 0 until operations.length()) {
            operations.optJSONObject(i)?.let {
                result.add(JSONObject(it.toString()))
            }
        }

        result
    }

    fun getPending(): List<JSONObject> {
        return getAll().filter {
            it.optString("status") == PENDING
        }
    }

    fun getNext(): JSONObject? {
        return getPending().firstOrNull()
    }

    fun findById(id: String): JSONObject? {
        return getAll().firstOrNull {
            it.optString("id") == id
        }
    }

    fun markProcessing(id: String): QueueResult =
        updateOperation(id) { item ->

            if (item.optString("status") != PENDING) {
                return@updateOperation "Operação não está pendente."
            }

            item.put("status", PROCESSING)
            item.put("attempts", item.optInt("attempts") + 1)
            item.put("updatedAt", System.currentTimeMillis())
            item.put("error", "")

            null
        }

    fun markCompleted(
        id: String,
        confirmationReference: String
    ): QueueResult = updateOperation(id) { item ->

        if (item.optString("status") != PROCESSING) {
            return@updateOperation "Operação não está em processamento."
        }

        if (confirmationReference.isBlank()) {
            return@updateOperation "Referência de confirmação obrigatória."
        }

        item.put("status", COMPLETED)
        item.put("confirmationReference", confirmationReference)
        item.put("updatedAt", System.currentTimeMillis())

        null
    }

    fun markFailed(
        id: String,
        reason: String
    ): QueueResult = updateOperation(id) { item ->

        if (item.optString("status") != PROCESSING) {
            return@updateOperation "Operação não está em processamento."
        }

        item.put("status", FAILED)
        item.put("error", reason)
        item.put("updatedAt", System.currentTimeMillis())

        null
    }

    fun markUnknown(
        id: String,
        reason: String
    ): QueueResult = updateOperation(id) { item ->

        if (item.optString("status") != PROCESSING) {
            return@updateOperation "Operação não está em processamento."
        }

        item.put("status", UNKNOWN)
        item.put("error", reason)
        item.put("updatedAt", System.currentTimeMillis())

        null
    }

    fun retry(id: String): QueueResult =
        updateOperation(id) { item ->

            if (item.optString("status") != FAILED) {
                return@updateOperation "Só operações falhadas podem ser repetidas."
            }

            item.put("status", PENDING)
            item.put("updatedAt", System.currentTimeMillis())
            item.put("error", "")

            null
        }

    fun cancel(id: String): QueueResult =
        updateOperation(id) { item ->

            val status = item.optString("status")

            if (status != PENDING && status != FAILED) {
                return@updateOperation "Esta operação não pode ser cancelada."
            }

            item.put("status", CANCELLED)
            item.put("updatedAt", System.currentTimeMillis())

            null
        }

    /**
     * Operações interrompidas não são repetidas automaticamente.
     * São marcadas como UNKNOWN para verificação manual.
     */
    fun recoverInterruptedOperations(): Int =
        synchronized(lock) {

            val operations = readOperations()
            var changed = 0

            for (i in 0 until operations.length()) {
                val item = operations.optJSONObject(i) ?: continue

                if (item.optString("status") == PROCESSING) {
                    item.put("status", UNKNOWN)
                    item.put(
                        "error",
                        "Processamento interrompido. Verifique antes de repetir."
                    )
                    item.put("updatedAt", System.currentTimeMillis())
                    changed++
                }
            }

            if (changed > 0) {
                saveOperations(operations)
            }

            changed
        }

    fun getStatus(): QueueStatus {
        val all = getAll()

        return QueueStatus(
            pending = all.count { it.optString("status") == PENDING },
            processing = all.count { it.optString("status") == PROCESSING },
            completed = all.count { it.optString("status") == COMPLETED },
            failed = all.count {
                it.optString("status") == FAILED ||
                it.optString("status") == UNKNOWN
            },
            total = all.size
        )
    }

    fun clearCompleted(): Boolean = synchronized(lock) {
        val operations = readOperations()
        val remaining = JSONArray()

        for (i in 0 until operations.length()) {
            val item = operations.optJSONObject(i) ?: continue

            if (item.optString("status") != COMPLETED) {
                remaining.put(item)
            }
        }

        saveOperations(remaining)
    }

    private fun updateOperation(
        id: String,
        action: (JSONObject) -> String?
    ): QueueResult = synchronized(lock) {

        val operations = readOperations()
        var found = false
        var error: String? = null

        for (i in 0 until operations.length()) {
            val item = operations.optJSONObject(i) ?: continue

            if (item.optString("id") == id) {
                found = true
                error = action(item)
                break
            }
        }

        if (!found) {
            return@synchronized QueueResult(
                false,
                "Operação não encontrada.",
                id
            )
        }

        if (error != null) {
            return@synchronized QueueResult(false, error, id)
        }

        if (!saveOperations(operations)) {
            return@synchronized QueueResult(
                false,
                "Erro ao atualizar operação.",
                id
            )
        }

        QueueResult(true, "Operação atualizada.", id)
    }
}
