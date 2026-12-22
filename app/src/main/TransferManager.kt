package mz.cipnet.ultra

import android.content.Context
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TransferState(
    val ready: Boolean,
    val message: String,
    val operation: JSONObject? = null,
    val simNumber: Int? = null
)

data class TransferResult(
    val success: Boolean,
    val message: String,
    val operationId: String? = null
)

class TransferManager(context: Context) {

    private val queueManager = QueueManager(context)
    private val simManager = SimManager(context)
    private val salesManager = SalesManager(context)

    @Synchronized
    fun checkNextOperation(): TransferState {

        val operation = queueManager.getNext()
            ?: return TransferState(
                ready = false,
                message = "Não existem transferências pendentes."
            )

        val sim = simManager.getNextSim()

        if (sim == null) {
            return TransferState(
                ready = false,
                message = "Os dois cartões SIM atingiram o limite."
            )
        }

        return TransferState(
            ready = true,
            message = "Transferência disponível.",
            operation = operation,
            simNumber = sim
        )
    }

    @Synchronized
    fun beginOperation(id: String): TransferResult {

        val operation = queueManager.findById(id)
            ?: return TransferResult(
                false,
                "Operação não encontrada."
            )

        if (operation.optString("status") != QueueManager.PENDING) {
            return TransferResult(
                false,
                "Esta operação não está pendente."
            )
        }

        if (operation.optInt("attempts") >= 3) {
            return TransferResult(
                false,
                "Limite de tentativas atingido."
            )
        }

        if (simManager.getNextSim() == null) {
            return TransferResult(
                false,
                "Os dois cartões SIM atingiram o limite."
            )
        }

        val started = queueManager.markProcessing(id)

        return if (started) {
            TransferResult(true, "Operação iniciada.", id)
        } else {
            TransferResult(false, "Não foi possível iniciar a operação.")
        }
    }

    @Synchronized
    fun confirmSuccessfulTransfer(
        id: String,
        simUsed: Int,
        confirmationReference: String
    ): TransferResult {

        if (confirmationReference.isBlank()) {
            return TransferResult(
                false,
                "Confirmação inválida."
            )
        }

        if (simUsed !in 1..2) {
            return TransferResult(
                false,
                "Cartão SIM inválido."
            )
        }

        val operation = queueManager.findById(id)
            ?: return TransferResult(false, "Operação não encontrada.")

        if (operation.optString("status") != QueueManager.PROCESSING) {
            return TransferResult(
                false,
                "A operação não está em processamento."
            )
        }

        if (simManager.getNextSim() != simUsed) {
            return TransferResult(
                false,
                "O cartão SIM selecionado não corresponde à sequência."
            )
        }

        val date = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val sale = JSONObject().apply {
            put("id", id)
            put("numero", operation.optString("phone"))
            put("valor", operation.optDouble("amount"))
            put("mb", operation.optString("megabytes"))
            put("data", date)
            put("timestamp", System.currentTimeMillis())
            put("status", "COMPLETED")
            put("confirmation", confirmationReference)
            put("sim", simUsed)
        }

        // Registar a venda primeiro.
        if (!salesManager.registerConfirmedSale(sale)) {
            return TransferResult(
                false,
                "Não foi possível registar a venda."
            )
        }

        // Atualizar a fila.
        if (!queueManager.markCompleted(id, confirmationReference)) {
            salesManager.deleteSale(id)

            return TransferResult(
                false,
                "Não foi possível concluir a operação na fila."
            )
        }

        // Contabilizar a transferência no cartão SIM.
        if (!simManager.registerSuccessfulTransfer(simUsed)) {
            return TransferResult(
                false,
                "Venda concluída, mas houve um erro ao atualizar o contador SIM."
            )
        }

        return TransferResult(
            true,
            "Transferência registada com sucesso!",
            id
        )
    }

    @Synchronized
    fun reportFailure(
        id: String,
        reason: String
    ): TransferResult {

        val failed = queueManager.markFailed(id, reason)

        return if (failed) {
            TransferResult(true, "Falha registada.", id)
        } else {
            TransferResult(false, "Não foi possível registar a falha.")
        }
    }

    fun getSimStatus(): SimStatus {
        return simManager.getStatus()
    }

    fun getQueueStatus(): QueueStatus {
        return queueManager.getStatus()
    }
}
