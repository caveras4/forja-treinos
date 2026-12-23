package com.fitforge.treinos.domain

/**
 * Um exercício dentro do rascunho do treino. Carga, tempo e distância ficam como texto até salvar,
 * porque o usuário digita esses campos (e um texto pela metade, como "2,", não é número ainda).
 *
 * Só a meta da [measure] escolhida vale: [reps] para REPS, [durationText] para TIME e
 * [distanceText] para DISTANCE. As outras ficam guardadas para o usuário poder trocar e voltar.
 */
data class DraftItem(
    val exerciseId: String,
    val sets: Int = WorkoutRules.DEFAULT_SETS,
    val reps: Int = WorkoutRules.DEFAULT_REPS,
    val weightText: String = "",
    val measure: MeasureType = MeasureType.REPS,
    val durationText: String = WorkoutRules.DEFAULT_DURATION_SEC.toString(),
    val distanceText: String = ""
) {
    /** Segundos válidos, ou null. */
    val durationSec: Int? get() = parseDurationSec(durationText)

    /** Quilômetros válidos, ou null. */
    val distanceKm: Double? get() = DistanceFormat.parse(distanceText)

    /** Mensagem do primeiro problema do item, ou null se está tudo certo. */
    fun validate(): String? = when {
        WeightFormat.parse(weightText) == WeightInput.Invalid ->
            "Carga inválida (0 a ${WorkoutRules.WEIGHT_MAX.toInt()} kg)."
        measure == MeasureType.TIME && durationSec == null ->
            "Tempo inválido (${WorkoutRules.DURATION_RANGE.first} a ${WorkoutRules.DURATION_RANGE.last} segundos)."
        measure == MeasureType.DISTANCE && distanceKm == null ->
            "Distância inválida (0,01 a ${WorkoutRules.DISTANCE_MAX.toInt()} km)."
        else -> null
    }
}

/**
 * Rascunho de um treino em criação ou edição. Nada vai para o banco até o usuário salvar.
 * Todas as operações devolvem uma cópia nova, então o estado da tela é imutável.
 */
data class WorkoutDraft(
    val name: String = "",
    val focus: String = "",
    val colorKey: String = "emerald",
    val items: List<DraftItem> = emptyList()
) {
    val selectedIds: Set<String> get() = items.mapTo(LinkedHashSet()) { it.exerciseId }

    fun isSelected(exerciseId: String): Boolean = items.any { it.exerciseId == exerciseId }

    /**
     * Marca ou desmarca o exercício. Quem é marcado vai para o fim, então a ordem segue a seleção.
     * [measure] é a medida inicial do exercício (veja [MeasureType.defaultFor]).
     */
    fun toggle(exerciseId: String, measure: MeasureType = MeasureType.REPS): WorkoutDraft =
        if (isSelected(exerciseId)) remove(exerciseId)
        else copy(items = items + DraftItem(exerciseId, measure = measure))

    fun remove(exerciseId: String): WorkoutDraft =
        copy(items = items.filterNot { it.exerciseId == exerciseId })

    /** Move o item [fromId] para a posição atual de [toId] (arrastar e soltar). */
    fun move(fromId: String, toId: String): WorkoutDraft {
        val from = items.indexOfFirst { it.exerciseId == fromId }
        val to = items.indexOfFirst { it.exerciseId == toId }
        if (from < 0 || to < 0 || from == to) return this
        val list = items.toMutableList()
        list.add(to, list.removeAt(from))
        return copy(items = list)
    }

    fun update(exerciseId: String, transform: (DraftItem) -> DraftItem): WorkoutDraft =
        copy(items = items.map { if (it.exerciseId == exerciseId) transform(it) else it })

    fun setSets(exerciseId: String, sets: Int): WorkoutDraft =
        update(exerciseId) { it.copy(sets = sets.coerceIn(WorkoutRules.SETS_RANGE)) }

    fun setReps(exerciseId: String, reps: Int): WorkoutDraft =
        update(exerciseId) { it.copy(reps = reps.coerceIn(WorkoutRules.REPS_RANGE)) }

    fun setWeightText(exerciseId: String, text: String): WorkoutDraft =
        update(exerciseId) { it.copy(weightText = text) }

    fun setMeasure(exerciseId: String, measure: MeasureType): WorkoutDraft =
        update(exerciseId) { it.copy(measure = measure) }

    fun setDurationText(exerciseId: String, text: String): WorkoutDraft =
        update(exerciseId) { it.copy(durationText = text) }

    fun setDistanceText(exerciseId: String, text: String): WorkoutDraft =
        update(exerciseId) { it.copy(distanceText = text) }

    /** Remove exercícios que deixaram de existir (ex.: personalizado excluído). */
    fun retainExisting(existingIds: Set<String>): WorkoutDraft =
        copy(items = items.filter { it.exerciseId in existingIds })

    /** Valida tudo de uma vez. Lista vazia = pode salvar. */
    fun validate(): DraftErrors {
        val itemErrors = items
            .mapNotNull { item -> item.validate()?.let { item.exerciseId to it } }
            .toMap()
        return DraftErrors(
            name = WorkoutRules.validateName(name),
            focus = WorkoutRules.validateFocus(focus),
            exercises = WorkoutRules.validateExerciseCount(items.size),
            items = itemErrors
        )
    }
}

data class DraftErrors(
    val name: String? = null,
    val focus: String? = null,
    val exercises: String? = null,
    val items: Map<String, String> = emptyMap()
) {
    val isEmpty: Boolean get() = name == null && focus == null && exercises == null && items.isEmpty()
}
