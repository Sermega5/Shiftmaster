package com.shiftmaster.app.data

import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/**
 * Única fuente de verdad de los datos de turnos.
 *
 * Se encarga de persistir la configuración, de generar las asignaciones derivadas de los
 * patrones semanales y de limpiar las ocurrencias que dejan de ser válidas.
 */
class ShiftRepository(private val dao: ShiftDao) {

    // ------------------------------------------------------------- Consultas

    fun observeShiftTypes(): Flow<List<ShiftType>> = dao.observeShiftTypes()

    fun observePatterns(): Flow<List<WeeklyPattern>> = dao.observePatterns()

    fun observeShiftType(id: Long): Flow<ShiftType?> = dao.observeShiftType(id)

    fun observeAssignments(from: LocalDate, to: LocalDate): Flow<List<ShiftAssignment>> =
        dao.observeAssignmentsBetween(from.toEpochDay(), to.toEpochDay())

    suspend fun shiftTypes(): List<ShiftType> = dao.getShiftTypes()

    suspend fun shiftType(id: Long): ShiftType? = dao.getShiftType(id)

    suspend fun assignmentsBetween(from: LocalDate, to: LocalDate): List<ShiftAssignment> =
        dao.getAssignmentsBetween(from.toEpochDay(), to.toEpochDay())

    suspend fun patternsForShift(shiftTypeId: Long): List<WeeklyPattern> =
        dao.getPatternsForShift(shiftTypeId)

    // ---------------------------------------------------------------- Turnos

    /**
     * Crea o actualiza un tipo de turno. [repeatDays] contiene los días de la semana
     * (1 = lunes … 7 = domingo) en los que el turno se repite semanalmente.
     */
    suspend fun saveShiftType(shiftType: ShiftType, repeatDays: Set<Int>): Long {
        val id = if (shiftType.id == 0L) {
            dao.insertShiftType(shiftType)
        } else {
            dao.updateShiftType(shiftType)
            shiftType.id
        }
        syncPatterns(id, repeatDays)
        return id
    }

    suspend fun deleteShiftType(id: Long) {
        dao.getShiftType(id)?.let { dao.deleteShiftType(it) }
    }

    /**
     * Ajusta los patrones semanales del turno para que coincidan exactamente con [repeatDays].
     * Los patrones nuevos se anclan al lunes de la semana actual.
     */
    private suspend fun syncPatterns(shiftTypeId: Long, repeatDays: Set<Int>) {
        val anchor = LocalDate.now().with(java.time.DayOfWeek.MONDAY).toEpochDay()
        val existing = dao.getPatternsForShift(shiftTypeId)
        existing.filter { it.dayOfWeek !in repeatDays }.forEach { dao.deletePatternById(it.id) }
        val present = existing.map { it.dayOfWeek }.toSet()
        repeatDays.filter { it !in present }.forEach { day ->
            dao.insertPattern(
                WeeklyPattern(
                    shiftTypeId = shiftTypeId,
                    dayOfWeek = day,
                    anchorEpochDay = anchor,
                ),
            )
        }
    }

    // ----------------------------------------------------------- Asignaciones

    /**
     * Asigna [shiftTypeId] al día [date]. Si [repeatWeekly] es `true` se crea además el patrón
     * semanal correspondiente al día de la semana de [date].
     */
    suspend fun assignShift(date: LocalDate, shiftTypeId: Long, repeatWeekly: Boolean): Long {
        if (repeatWeekly) {
            val dayOfWeek = date.dayOfWeek.value
            val alreadyRepeating = dao.getPatternsForShift(shiftTypeId).any { it.dayOfWeek == dayOfWeek }
            if (!alreadyRepeating) {
                dao.insertPattern(
                    WeeklyPattern(
                        shiftTypeId = shiftTypeId,
                        dayOfWeek = dayOfWeek,
                        anchorEpochDay = date.toEpochDay(),
                    ),
                )
            }
        }
        val existing = dao.findAssignment(shiftTypeId, date.toEpochDay())
        if (existing != null) {
            if (existing.alarmsMuted) dao.updateAssignment(existing.copy(alarmsMuted = false))
            return existing.id
        }
        return dao.insertAssignment(
            ShiftAssignment(shiftTypeId = shiftTypeId, epochDay = date.toEpochDay()),
        )
    }

    suspend fun updateAssignment(assignment: ShiftAssignment) = dao.updateAssignment(assignment)

    suspend fun removeAssignment(assignment: ShiftAssignment) = dao.deleteAssignmentById(assignment.id)

    /** Elimina la ocurrencia y, si el usuario lo pide, también el patrón que la genera. */
    suspend fun removeAssignmentAndPattern(assignment: ShiftAssignment, removePattern: Boolean) {
        if (removePattern) {
            assignment.patternId?.let { dao.deletePatternById(it) }
        }
        dao.deleteAssignmentById(assignment.id)
    }

    /** Elimina todas las ocurrencias de un patrón que el usuario no haya personalizado. */
    suspend fun removePatternOccurrences(patternId: Long, from: LocalDate) {
        val generated = dao.getGeneratedAssignments(patternId, from.toEpochDay())
        if (generated.isNotEmpty()) dao.deleteAssignmentsByIds(generated.map { it.id })
        dao.deletePatternById(patternId)
    }

    suspend fun clearAllData() {
        dao.deleteAllAssignments()
        dao.deleteAllPatterns()
        dao.deleteAllShiftTypes()
    }

    // -------------------------------------------------------- Patrones

    /**
     * Materializa los patrones semanales en asignaciones concretas entre [from] y [to].
     *
     * - Crea las ocurrencias que falten.
     * - Elimina las ocurrencias generadas que ya no corresponden a ningún patrón
     *   (patrón borrado o día desactivado), respetando siempre las personalizadas por el usuario.
     */
    suspend fun materializePatterns(from: LocalDate, to: LocalDate) {
        val patterns = dao.getPatterns().filter { it.enabled }
        val existing = dao.getAssignmentsBetween(from.toEpochDay(), to.toEpochDay())

        val knownPatternDays = existing
            .mapNotNull { assignment -> assignment.patternId?.let { it to assignment.epochDay } }
            .toMutableSet()
        val knownShiftDays = existing
            .map { it.shiftTypeId to it.epochDay }
            .toMutableSet()

        val toInsert = mutableListOf<ShiftAssignment>()
        patterns.forEach { pattern ->
            var date = pattern.anchorEpochDay.let { LocalDate.ofEpochDay(it) }
            if (date.isBefore(from)) date = from
            while (!date.isAfter(to)) {
                val epochDay = date.toEpochDay()
                val key = pattern.id to epochDay
                val shiftKey = pattern.shiftTypeId to epochDay
                if (pattern.matches(date) && key !in knownPatternDays && shiftKey !in knownShiftDays) {
                    toInsert += ShiftAssignment(
                        shiftTypeId = pattern.shiftTypeId,
                        epochDay = epochDay,
                        patternId = pattern.id,
                    )
                    knownPatternDays += key
                    knownShiftDays += shiftKey
                }
                date = date.plusDays(1)
            }
        }
        if (toInsert.isNotEmpty()) dao.insertAssignments(toInsert)

        val stale = existing.filter { assignment ->
            val patternId = assignment.patternId ?: return@filter false
            if (assignment.customized) return@filter false
            val pattern = patterns.firstOrNull { it.id == patternId }
            pattern == null || !pattern.matches(LocalDate.ofEpochDay(assignment.epochDay))
        }
        if (stale.isNotEmpty()) dao.deleteAssignmentsByIds(stale.map { it.id })
    }
}
