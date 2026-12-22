package com.fitforge.treinos.domain

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/** Limites usados na criação, na edição e na importação de treinos. */
object WorkoutRules {
    const val NAME_MIN = 2
    const val NAME_MAX = 48
    const val FOCUS_MAX = 80
    const val EXERCISES_MIN = 1
    const val EXERCISES_MAX = 30
    val SETS_RANGE = 1..10
    val REPS_RANGE = 1..100
    const val WEIGHT_MAX = 500.0
    const val DEFAULT_SETS = 3
    const val DEFAULT_REPS = 12

    /** Tempo é sempre em segundos: de 1 s a 1 hora. */
    val DURATION_RANGE = 1..3600
    const val DEFAULT_DURATION_SEC = 30

    /** Distância em km, com até 2 casas: de 0,01 a 100 km. */
    const val DISTANCE_MIN = 0.01
    const val DISTANCE_MAX = 100.0
    const val EXERCISE_NAME_MIN = 2
    const val EXERCISE_NAME_MAX = 48

    fun validateName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Informe o nome do treino."
            trimmed.length < NAME_MIN -> "O nome deve ter pelo menos $NAME_MIN caracteres."
            trimmed.length > NAME_MAX -> "O nome deve ter no máximo $NAME_MAX caracteres."
            else -> null
        }
    }

    fun validateFocus(focus: String): String? =
        if (focus.trim().length > FOCUS_MAX) "O foco deve ter no máximo $FOCUS_MAX caracteres." else null

    fun validateExerciseCount(count: Int): String? = when {
        count < EXERCISES_MIN -> "Adicione pelo menos um exercício."
        count > EXERCISES_MAX -> "O treino pode ter no máximo $EXERCISES_MAX exercícios."
        else -> null
    }

    fun validateExerciseName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.length < EXERCISE_NAME_MIN -> "O nome deve ter pelo menos $EXERCISE_NAME_MIN caracteres."
            trimmed.length > EXERCISE_NAME_MAX -> "O nome deve ter no máximo $EXERCISE_NAME_MAX caracteres."
            else -> null
        }
    }

    fun isValidWeight(weight: Double): Boolean = !weight.isNaN() && weight in 0.0..WEIGHT_MAX

    fun isValidDuration(sec: Int): Boolean = sec in DURATION_RANGE

    fun isValidDistance(km: Double): Boolean = !km.isNaN() && km in DISTANCE_MIN..DISTANCE_MAX
}

/** Resultado da leitura do campo de carga digitado pelo usuário. */
sealed interface WeightInput {
    /** Campo vazio: exercício sem carga (ex.: peso do corpo). */
    data object Empty : WeightInput
    data class Value(val kg: Double) : WeightInput
    data object Invalid : WeightInput
}

/** "40", "12,5": no máximo 2 casas e vírgula como separador. Usado na carga e na distância. */
private val decimalBr = DecimalFormat("0.##", DecimalFormatSymbols(Locale("pt", "BR")))

object WeightFormat {
    /** Aceita vírgula ou ponto como separador decimal. */
    fun parse(text: String): WeightInput {
        val normalized = text.trim().replace(',', '.')
        if (normalized.isEmpty()) return WeightInput.Empty
        val value = normalized.toDoubleOrNull() ?: return WeightInput.Invalid
        return if (WorkoutRules.isValidWeight(value)) WeightInput.Value(value) else WeightInput.Invalid
    }

    /** Texto para o campo de edição: "40", "12,5" ou vazio. */
    fun toInput(kg: Double?): String = kg?.let { decimalBr.format(it) } ?: ""

    /** Texto para exibição: "40 kg", "12,5 kg" ou "Sem carga". */
    fun display(kg: Double?): String =
        if (kg == null || kg == 0.0) "Sem carga" else "${decimalBr.format(kg)} kg"

    /** Soma [delta] à carga atual, sem sair de 0..500. Zero vira "sem carga" (null). */
    fun step(current: Double?, delta: Double): Double? {
        val next = ((current ?: 0.0) + delta).coerceIn(0.0, WorkoutRules.WEIGHT_MAX)
        return if (next == 0.0) null else next
    }
}

object DistanceFormat {

    /** Aceita vírgula ou ponto. Devolve null se o campo estiver vazio, inválido ou fora de 0,01..100 km. */
    fun parse(text: String): Double? {
        val value = text.trim().replace(',', '.').toDoubleOrNull() ?: return null
        return value.takeIf { WorkoutRules.isValidDistance(it) }
    }

    /** Texto para o campo de edição: "2,5" ou vazio. */
    fun toInput(km: Double?): String = km?.let { decimalBr.format(it) } ?: ""

    /** Texto para exibição: "2,5 km" ou "—". */
    fun display(km: Double?): String = km?.let { "${decimalBr.format(it)} km" } ?: "—"
}

/** Lê o campo de segundos. Devolve null se estiver vazio, inválido ou fora de 1..3600. */
fun parseDurationSec(text: String): Int? =
    text.trim().toIntOrNull()?.takeIf { WorkoutRules.isValidDuration(it) }

/** Grupos musculares, na ordem em que aparecem na lista. */
object MuscleGroups {
    /** Grupo para exercícios aeróbicos (esteira, bicicleta...). O catálogo ainda não tem nenhum: é para os personalizados. */
    const val CARDIO = "Cardio"

    val ORDER = listOf(
        "Peito", "Costas", "Ombros", "Bíceps", "Tríceps", "Antebraço",
        "Quadríceps", "Posterior", "Glúteos", "Panturrilha", "Abdômen", CARDIO
    )

    fun sortIndex(group: String): Int = ORDER.indexOf(group).let { if (it < 0) ORDER.size else it }

    /** Sugestão de foco a partir dos grupos dos exercícios, na ordem em que aparecem. */
    fun suggestFocus(groups: List<String>): String {
        val distinct = groups.distinct()
        return when (distinct.size) {
            0 -> ""
            1 -> distinct[0]
            else -> distinct.dropLast(1).joinToString(", ") + " e " + distinct.last()
        }.take(WorkoutRules.FOCUS_MAX)
    }
}

/** Gera "Treino A (2)", "Treino A (3)"... quando o nome já existe. */
fun uniqueName(name: String, existing: Collection<String>): String {
    val taken = existing.map { it.trim().lowercase() }.toSet()
    val base = name.trim()
    if (base.lowercase() !in taken) return base
    var n = 2
    while (true) {
        val suffix = " ($n)"
        val candidate = base.take(WorkoutRules.NAME_MAX - suffix.length) + suffix
        if (candidate.lowercase() !in taken) return candidate
        n++
    }
}
