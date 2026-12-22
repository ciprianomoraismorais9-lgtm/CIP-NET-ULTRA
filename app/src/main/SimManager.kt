package mz.cipnet.ultra

import android.content.Context

data class SimStatus(
    val sim1Count: Int,
    val sim2Count: Int,
    val activeSim: Int,
    val remaining: Int,
    val exhausted: Boolean
)

class SimManager(context: Context) {

    private val database = DatabaseManager(context)

    companion object {
        const val LIMIT = 10
        const val SIM1 = 1
        const val SIM2 = 2
    }

    @Synchronized
    fun getNextSim(): Int? {

        val sim1 = database.getSimCount(SIM1)
        val sim2 = database.getSimCount(SIM2)

        if (database.getActiveSim() == SIM1) {

            if (sim1 < LIMIT) return SIM1

            database.saveActiveSim(SIM2)
        }

        if (database.getActiveSim() == SIM2) {

            if (sim2 < LIMIT) return SIM2
        }

        return null
    }

    @Synchronized
    fun registerSuccessfulTransfer(sim: Int): Boolean {

        if (sim != getNextSim()) return false

        val atual = database.getSimCount(sim)

        if (atual >= LIMIT) return false

        database.saveSimCount(sim, atual + 1)

        if (sim == SIM1 && atual + 1 >= LIMIT) {
            database.saveActiveSim(SIM2)
        }

        return true
    }

    fun getStatus(): SimStatus {

        val sim1 = database.getSimCount(SIM1)
        val sim2 = database.getSimCount(SIM2)

        val active = database.getActiveSim()

        val restante = when (active) {
            SIM1 -> LIMIT - sim1
            SIM2 -> LIMIT - sim2
            else -> 0
        }

        return SimStatus(
            sim1Count = sim1,
            sim2Count = sim2,
            activeSim = active,
            remaining = restante.coerceAtLeast(0),
            exhausted = sim1 >= LIMIT && sim2 >= LIMIT
        )
    }

    @Synchronized
    fun resetCycle() {

        database.resetSimCount(SIM1)
        database.resetSimCount(SIM2)

        database.saveActiveSim(SIM1)
    }

    fun getSimName(): String {

        return when (getNextSim()) {
            SIM1 -> "SIM 1"
            SIM2 -> "SIM 2"
            else -> "TODOS OS CARTÕES ESGOTADOS"
        }
    }

    fun canTransfer(): Boolean {
        return getNextSim() != null
    }
}
