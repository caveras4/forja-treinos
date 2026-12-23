package com.fitforge.treinos.domain

/**
 * Como a meta de um exercício é medida dentro do treino.
 *
 * O Room grava o enum no banco pelo nome ("REPS", "TIME", "DISTANCE"). O [jsonKey] é o nome
 * em português usado no JSON de importação/exportação.
 */
enum class MeasureType(val jsonKey: String, val label: String) {
    /** Séries × repetições (o padrão, e o comportamento antigo do app). */
    REPS("repeticoes", "Reps"),

    /** Séries × segundos. Ex.: prancha 3 × 45 s, esteira 1 × 1200 s. */
    TIME("tempo", "Tempo"),

    /** Séries × quilômetros. Ex.: esteira 1 × 2,5 km. */
    DISTANCE("distancia", "Distância");

    companion object {
        /** Exercícios do catálogo feitos por tempo (isometria). */
        val TIMED_CATALOG_IDS = setOf("prancha", "prancha-lateral")

        fun fromJsonKey(key: String): MeasureType? = entries.firstOrNull { it.jsonKey == key }

        /**
         * Medida sugerida quando o exercício entra no treino. É só um ponto de partida:
         * no editor dá para trocar para qualquer uma das três.
         */
        fun defaultFor(exerciseId: String, muscleGroup: String?): MeasureType = when {
            exerciseId in TIMED_CATALOG_IDS -> TIME
            muscleGroup == MuscleGroups.CARDIO -> TIME
            else -> REPS
        }
    }
}

/** Texto da meta de um exercício, conforme a medida: "10", "45 s" ou "2,5 km". */
object MeasureFormat {

    fun seconds(sec: Int?): String = sec?.let { "$it s" } ?: "—"

    /** Valor curto, usado em "3 × 10" ou "3 × 45 s". */
    fun target(measure: MeasureType, reps: Int, durationSec: Int?, distanceKm: Double?): String = when (measure) {
        MeasureType.REPS -> reps.toString()
        MeasureType.TIME -> seconds(durationSec)
        MeasureType.DISTANCE -> DistanceFormat.display(distanceKm)
    }

    /** Rótulo do bloco de informação na tela do treino. */
    fun targetLabel(measure: MeasureType): String = when (measure) {
        MeasureType.REPS -> "Repetições"
        MeasureType.TIME -> "Tempo"
        MeasureType.DISTANCE -> "Distância"
    }
}
