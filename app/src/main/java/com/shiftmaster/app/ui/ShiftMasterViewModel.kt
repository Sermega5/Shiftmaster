package com.shiftmaster.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shiftmaster.app.ShiftMasterApplication
import com.shiftmaster.app.alarm.AlarmEvent
import com.shiftmaster.app.alarm.AlarmPlanner
import com.shiftmaster.app.data.ShiftAssignment
import com.shiftmaster.app.data.ShiftType
import com.shiftmaster.app.data.WeeklyPattern
import com.shiftmaster.app.util.TimeUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth

/** Modo de visualización del calendario: por semanas o por meses. */
enum class CalendarViewMode { WEEK, MONTH }

/**
 * ViewModel único de la aplicación.
 *
 * Expone el estado del calendario, los turnos configurados y las próximas alarmas, y concentra
 * todas las acciones de escritura. Después de cada cambio relevante se recalcula el plan de
 * alarmas para que la programación del sistema siempre refleje la configuración actual.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ShiftMasterViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ShiftMasterApplication
    private val repository = app.repository
    private val coordinator = app.alarmCoordinator

    private val _weekStart = MutableStateFlow(TimeUtils.startOfWeek(LocalDate.now()))
    val weekStart: StateFlow<LocalDate> = _weekStart.asStateFlow()

    private val _month = MutableStateFlow(YearMonth.from(LocalDate.now()))
    val currentMonth: StateFlow<YearMonth> = _month.asStateFlow()

    private val _viewMode = MutableStateFlow(CalendarViewMode.WEEK)
    val viewMode: StateFlow<CalendarViewMode> = _viewMode.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    /** Se incrementa tras cada escritura para forzar el recálculo de las consultas derivadas. */
    private val revision = MutableStateFlow(0)

    val shiftTypes: StateFlow<List<ShiftType>> = repository.observeShiftTypes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val patterns: StateFlow<List<WeeklyPattern>> = repository.observePatterns()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Asignaciones del periodo visible (semana o mes), con un día de margen a cada lado. */
    val visibleAssignments: StateFlow<List<ShiftAssignment>> =
        combine(_weekStart, _month, _viewMode, revision) { start, month, mode, _ ->
            when (mode) {
                CalendarViewMode.WEEK -> start.minusDays(1) to start.plusDays(7)
                CalendarViewMode.MONTH -> {
                    val grid = TimeUtils.monthGrid(month.atDay(1))
                    grid.first().minusDays(1) to grid.last().plusDays(1)
                }
            }
        }
            .flatMapLatest { (from, to) -> repository.observeAssignments(from, to) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val futureAssignments: StateFlow<List<ShiftAssignment>> =
        revision.map { LocalDate.now() }
            .flatMapLatest { today ->
                repository.observeAssignments(
                    today.minusDays(1),
                    today.plusDays(AlarmPlanner.HORIZON_DAYS.toLong()),
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Próximas alarmas que sonarán, ordenadas por hora. */
    val upcomingAlarms: StateFlow<List<AlarmEvent>> =
        combine(shiftTypes, futureAssignments, revision) { shifts, assignments, _ ->
            if (shifts.isEmpty() || assignments.isEmpty()) {
                emptyList()
            } else {
                AlarmPlanner.buildPlan(
                    assignments = assignments,
                    shifts = shifts.associateBy { it.id },
                    from = LocalDate.now(),
                    now = LocalDateTime.now(),
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            // Primer arranque: materializa los patrones y programa las alarmas existentes.
            coordinator.rescheduleAll()
            revision.value++
        }
    }

    // ------------------------------------------------------------ Navegación

    fun setViewMode(mode: CalendarViewMode) {
        _viewMode.value = mode
    }

    fun moveWeek(weeks: Long) {
        val newStart = _weekStart.value.plusWeeks(weeks)
        _weekStart.value = newStart
        // Mantiene el mes en sintonía con la semana visible (usando el día central de la semana).
        _month.value = YearMonth.from(newStart.plusDays(3))
    }

    fun moveMonth(months: Long) {
        val newMonth = _month.value.plusMonths(months)
        _month.value = newMonth
        _weekStart.value = TimeUtils.startOfWeek(newMonth.atDay(1))
    }

    fun goToToday() {
        val today = LocalDate.now()
        _weekStart.value = TimeUtils.startOfWeek(today)
        _month.value = YearMonth.from(today)
    }

    // ---------------------------------------------------------------- Turnos

    suspend fun loadShift(id: Long): ShiftType? = repository.shiftType(id)

    suspend fun loadRepeatDays(shiftId: Long): Set<Int> =
        repository.patternsForShift(shiftId).map { it.dayOfWeek }.toSet()

    fun saveShiftType(shiftType: ShiftType, repeatDays: Set<Int>, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repository.saveShiftType(shiftType, repeatDays)
            coordinator.rescheduleAll()
            revision.value++
            onSaved(id)
        }
    }

    fun deleteShiftType(shiftTypeId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteShiftType(shiftTypeId)
            coordinator.rescheduleAll()
            revision.value++
            onDeleted()
        }
    }

    // ----------------------------------------------------------- Asignaciones

    fun assignShift(date: LocalDate, shiftTypeId: Long, repeatWeekly: Boolean) {
        viewModelScope.launch {
            repository.assignShift(date, shiftTypeId, repeatWeekly)
            coordinator.rescheduleAll()
            revision.value++
        }
    }

    fun updateAssignment(assignment: ShiftAssignment) {
        viewModelScope.launch {
            repository.updateAssignment(assignment)
            coordinator.rescheduleAll()
            revision.value++
        }
    }

    fun removeAssignment(assignment: ShiftAssignment, removePattern: Boolean = false) {
        viewModelScope.launch {
            repository.removeAssignmentAndPattern(assignment, removePattern)
            coordinator.rescheduleAll()
            revision.value++
            _messages.emit("Turno quitado del calendario")
        }
    }

    // ---------------------------------------------------------------- Alarmas

    fun testAlarm(shiftType: ShiftType) {
        coordinator.testAlarm(shiftType)
        viewModelScope.launch {
            _messages.emit(app.getString(com.shiftmaster.app.R.string.editor_test_alarm_done))
        }
    }

    fun rescheduleAlarms() {
        viewModelScope.launch {
            val count = coordinator.rescheduleAll()
            revision.value++
            _messages.emit(app.getString(com.shiftmaster.app.R.string.settings_reschedule_done, count))
        }
    }

    fun canScheduleExactAlarms(): Boolean = coordinator.canScheduleExactAlarms()

    // ------------------------------------------------------------------ Datos

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            coordinator.rescheduleAll()
            revision.value++
            _messages.emit("Datos eliminados")
        }
    }
}
