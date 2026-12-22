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

    fun checkNextOperation(): TransferState {

        val operation = queueManager.getNext()
            ?: return TransferState(
                false,
                "Não existem operações pendentes."
            )

        val sim = simManager.getNextSim()
            ?: return TransferState(
                false,
                "Limite dos dois cartões atingido."
            )

        return TransferState(
            true,
            "Operação pronta para iniciar.",
            operation,
            sim
        )
    }

    fun beginOperation(id: String): TransferResult {

        val operation = queueManager.findById(id)
            ?: return TransferResult(
                false,
                "Operação não encontrada.",
                id
            )

        if (operation.optString("status") != QueueManager.PENDING) {
            return TransferResult(
                false,
                "Esta operação não está pendente.",
                id
            )
        }

        val sim = simManager.getNextSim()

        if (sim == null) {
            return TransferResult(
                false,
                "Os dois cartões atingiram o limite.",
                id
            )
        }

        val result = queueManager.markProcessing(id)

        return if (result.success) {
            TransferResult(
                true,
                "Operação iniciada. Utilize o SIM $sim.",
                id
            )
        } else {
            TransferResult(false, result.message, id)
        }
    }

    fun confirmSuccessfulTransfer(
        id: String,
        simUsed: Int,
        confirmationReference: String
    ): TransferResult {

        if (confirmationReference.isBlank()) {
            return TransferResult(
                false,
                "Informe a referência de confirmação.",
                id
            )
        }

        if (simUsed !in 1..2) {
            return TransferResult(
                false,
                "Cartão SIM inválido.",
                id
            )
        }

        val operation = queueManager.findById(id)
            ?: return TransferResult(
                false,
                "Operação não encontrada.",
                id
            )

        if (operation.optString("status") != QueueManager.PROCESSING) {
            return TransferResult(
                false,
                "A operação não está em processamento.",
                id
            )
        }

        if (simManager.getNextSim() != simUsed) {
            return TransferResult(
                false,
                "O cartão selecionado não corresponde à sequência.",
                id
            )
        }

        val data = SimpleDateFormat(
            "yyyy-MM-dd",
            Locale.getDefault()
        ).format(Date())

        val sale = JSONObject().apply {
            put("id", id)
            put("numero", operation.optString("phone"))
            put("valor", operation.optDouble("amount"))
            put("mb", operation.optString("megabytes"))
            put("data", data)
            put("timestamp", System.currentTimeMillis())
            put("status", "COMPLETED")
            put("confirmation", confirmationReference)
            put("sim", simUsed)
        }

        // Primeiro regista a venda.
        val saleSaved = salesManager.registerConfirmedSale(sale)

        if (!saleSaved) {
            return TransferResult(
                false,
                "Não foi possível registar a venda. Verifique o histórico antes de repetir.",
                id
            )
        }

        // Depois atualiza a fila.
        val queueResult = queueManager.markCompleted(
            id,
            confirmationReference
        )

        if (!queueResult.success) {
            return TransferResult(
                false,
                "A venda foi registada, mas a fila não foi atualizada. Não repita a transferência.",
                id
            )
        }

        // Atualiza o contador do cartão utilizado.
        val simUpdated = simManager.registerSuccessfulTransfer(simUsed)

        if (!simUpdated) {
            return TransferResult(
                false,
                "Venda concluída. Atenção: o contador do SIM precisa de verificação.",
                id
            )
        }

        return TransferResult(
            true,
            "Transferência registada com sucesso!",
            id
        )
    }

    fun reportFailure(
        id: String,
        reason: String
    ): TransferResult {

        val result = queueManager.markFailed(id, reason)

        return TransferResult(
            result.success,
            result.message,
            id
        )
    }

    fun getSimStatus(): SimStatus {
        return simManager.getStatus()
    }

    fun getQueueStatus(): QueueStatus {
        return queueManager.getStatus()
    }
}
