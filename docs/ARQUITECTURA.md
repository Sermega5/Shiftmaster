# Arquitectura de ShiftMaster

## 1. Visión general

ShiftMaster es una aplicación Android **monomódulo** escrita en **Kotlin** con **Jetpack Compose**
(Material 3). Sigue una arquitectura por capas con dependencias unidireccionales:

```
        ┌───────────────────────────────────────────────┐
        │                     UI                        │
        │  Compose (Screens)  ──►  ShiftMasterViewModel │
        └───────────────┬───────────────────────────────┘
                        │  (StateFlow / acciones)
        ┌───────────────▼───────────────────────────────┐
        │              Dominio / Servicios               │
        │  ShiftRepository        AlarmCoordinator       │
        │  AlarmPlanner (puro)    AlarmScheduler         │
        └───────────────┬───────────────────────────────┘
                        │
        ┌───────────────▼───────────────────────────────┐
        │                 Infraestructura                │
        │  Room (ShiftDao / ShiftDatabase)               │
        │  AlarmManager, WorkManager, Notifications      │
        └───────────────────────────────────────────────┘
```

No se usa ningún framework de inyección de dependencias: el grafo se construye a mano en
`ShiftMasterApplication` y se accede a él desde cualquier `Context` con la extensión
`Context.shiftMaster`.

## 2. Pila tecnológica

| Elemento | Versión |
| --- | --- |
| Kotlin | 2.0.20 |
| Android Gradle Plugin | 8.5.2 |
| Gradle | 8.9 |
| JDK | 17 |
| compileSdk / targetSdk | 34 (Android 14) |
| minSdk | 26 (Android 8.0) |
| Jetpack Compose (BOM) | 2024.09.03 |
| Material 3 | (BOM) |
| Navigation Compose | 2.8.2 |
| Room (+ KSP) | 2.6.1 |
| WorkManager | 2.9.1 |

`java.time` (`LocalDate`, `LocalDateTime`) se usa en todo el código; está disponible de forma nativa
gracias a `minSdk 26`, sin necesidad de *desugaring*.

## 3. Modelo de datos (Room)

Base de datos `shiftmaster.db`, versión 1.

### 3.1 `ShiftType` — tipo de turno
| Campo | Descripción |
| --- | --- |
| `name` | Nombre identificativo («Mañana», «Tarde»…) |
| `startMinuteOfDay`, `endMinuteOfDay` | Horario en **minutos desde medianoche** (0–1439) |
| `colorArgb` | Color distintivo en el calendario |
| `alarmEnabled`, `alarmOffsetMinutes`, `alarmAtFixedTime`, `alarmMinuteOfDay` | Configuración de la alarma |
| `soundEnabled`, `ringtoneUri`, `vibrate`, `snoozeMinutes` | Sonido, vibración y posposición |

Propiedades derivadas: `crossesMidnight` (fin ≤ inicio ⇒ termina al día siguiente) y
`durationMinutes`.

### 3.2 `ShiftAssignment` — ocurrencia en un día
Referencia a `ShiftType` con `onDelete = CASCADE`. Campos destacados:
- `epochDay`: día del calendario como `LocalDate.toEpochDay()`.
- `patternId`: patrón que la generó, o `null` si es manual.
- `customized`: impide que el regenerador de patrones sobrescriba la ocurrencia.
- `customStartMinuteOfDay` / `customEndMinuteOfDay`: horario propio del día.
- `alarmOffsetMinutesOverride`, `alarmsMuted`, `note`.

Índices por `epochDay`, `shiftTypeId` y `(shiftTypeId, epochDay)`.

### 3.3 `WeeklyPattern` — repetición semanal
`shiftTypeId`, `dayOfWeek` (1 = lunes … 7 = domingo), `anchorEpochDay` (primer día desde el que el
patrón genera ocurrencias) y `enabled`. El método `matches(date)` decide si un patrón aplica a una
fecha.

### 3.4 `ShiftDao` y `ShiftRepository`
El DAO expone **Flows** para las consultas reactivas de la UI y funciones `suspend` para las
escrituras. El repositorio es la única fuente de verdad y encapsula:

- `saveShiftType(shiftType, repeatDays)`: alta/edición y sincronización de patrones.
- `assignShift(date, shiftTypeId, repeatWeekly)`: asigna un día (y opcionalmente crea el patrón).
- `materializePatterns(from, to)`: convierte los patrones en ocurrencias concretas dentro del
  horizonte, crea las que faltan y elimina las obsoletas **respetando las personalizadas**.
- `removeAssignmentAndPattern(...)`, `clearAllData()`.

## 4. Motor de alarmas

### 4.1 `AlarmPlanner` (lógica pura, sin Android)
Calcula qué alarmas deben existir:

- `effectiveStartMinute` / `effectiveEndMinute`: hora efectiva de una ocurrencia (personalizada o la
  del turno).
- `triggerDateTime(...)`: momento exacto de disparo, según modo *relativo* (`inicio − aviso`) o
  *hora fija*.
- `producesAlarm(...)`: la alarma suena si el turno la tiene activada y la ocurrencia no está
  silenciada.
- `buildPlan(...)`: devuelve la lista de `AlarmEvent` ordenada por hora, descartando las pasadas y
  limitándola a `MAX_ALARMS` (250) dentro de un horizonte de `HORIZON_DAYS` (60) días.

Al ser puro, el mismo cálculo alimenta tanto la programación real como la lista de «próximas
alarmas» de la UI.

### 4.2 `AlarmScheduler`
Traduce los `AlarmEvent` a `AlarmManager`:

- `setExactAndAllowWhileIdle(RTC_WAKEUP, ...)` si hay permiso de alarmas exactas; si no, degrada a
  `setAndAllowWhileIdle`.
- `PendingIntent` con un `data` URI único (`shiftmaster://alarm/<kind>/<assignmentId>`) y un
  `requestCode` derivado, de modo que dos alarmas nunca se sobrescriben.
- Soporta posposición (`scheduleSnooze`) y alarma de prueba (`scheduleTest`).

### 4.3 Cadena de disparo
```
AlarmManager ──► AlarmReceiver (BroadcastReceiver)
                     │  (payload serializado en el Intent)
                     ▼
             AlarmService (ForegroundService, tipo specialUse)
                     │  MediaPlayer (WAKE_LOCK) + VibrationEffect
                     ▼
             Notificación de alta prioridad + Activity a pantalla completa
```

El `AlarmReceiver` arranca el servicio en primer plano; si el sistema lo impide, publica al menos la
notificación. El `AlarmService` reproduce el tono en bucle (`MediaPlayer` con
`setWakeMode(PARTIAL_WAKE_LOCK)`), vibra con un patrón repetido y ofrece acciones **Detener** y
**Posponer** (que reprograma la alarma). El canal de notificación está silenciado a propósito: el
audio lo controla el servicio, evitando que suene dos veces.

### 4.4 Fiabilidad
- **Horizonte materializado** de 60 días: las alarmas existen aunque la app nunca se abra.
- **`AlarmRescheduleWorker`** (WorkManager): reprogramación inmediata al abrir la app y periódica
  cada 24 h para extender el horizonte.
- **`BootReceiver`**: reprograma tras `BOOT_COMPLETED`, `TIME_SET`, `TIMEZONE_CHANGED`,
  `MY_PACKAGE_REPLACED` y `QUICKBOOT_POWERON` (fabricantes no estándar).
- **Exención de batería** y **alarmas exactas**: la UI avisa y enlaza a los ajustes del sistema.

## 5. Capa de presentación (Compose)

- **`MainActivity`**: `ComponentActivity` con `enableEdgeToEdge`, tema Material 3, petición del
  permiso de notificaciones y un `Scaffold` con `NavigationBar` + `NavHost`.
- **`ShiftMasterViewModel`** (`AndroidViewModel`): expone el estado como `StateFlow`
  (`weekStart`, `currentMonth`, `viewMode`, `shiftTypes`, `patterns`, `visibleAssignments`,
  `upcomingAlarms`) y centraliza las acciones de escritura. El flujo `visibleAssignments` adapta el
  rango consultado al modo activo (semana o mes). Tras cada cambio recalcula el plan de alarmas
  (`coordinator.rescheduleAll()`) e incrementa un contador `revision` que fuerza el recálculo de las
  consultas derivadas.
- **Pantallas**:
  - `calendar/WeekCalendarScreen`: calendario conmutable **semana/mes** (`SegmentedButton`) y modo
    **pintar** (se elige un turno y se tocan los días para asignarlo). En vista semanal usa rejilla
    de siete columnas en pantallas anchas (≥ 720 dp) y lista vertical en estrechas; en vista mensual
    muestra una cuadrícula de 7×6 con barras de color por día. Diálogos `AssignmentSheet` y
    `AssignmentEditDialog`.
  - `shifts/ShiftListScreen` y `shifts/ShiftEditorScreen`: CRUD completo de turnos con selector de
    hora, paleta de color, configuración de alarma y selector de repetición semanal.
  - `settings/SettingsScreen`: estado de permisos, reprogramación, próximas alarmas, borrado de datos
    y «Acerca de».
  - `alarm/AlarmActivity`: pantalla de alarma sobre el bloqueo con acciones Detener/Posponer.
- **Componentes reutilizables** en `ui/components` (chip de turno, selector de hora, filas de
  etiqueta, helpers de permisos) y **tema** fijo (claro/oscuro) en `ui/theme`.

El diseño es **responsive**: los layouts se adaptan al ancho disponible y a los diferentes tamaños de
pantalla mediante `BoxWithConstraints`.

## 6. Permisos y compatibilidad

| Permiso | Uso |
| --- | --- |
| `POST_NOTIFICATIONS` | Aviso de alarma (Android 13+) |
| `SCHEDULE_EXACT_ALARM` | Alarmas exactas (Android 12+) |
| `RECEIVE_BOOT_COMPLETED` | Reprogramación tras reinicio |
| `VIBRATE` / `WAKE_LOCK` | Vibración y CPU activa |
| `USE_FULL_SCREEN_INTENT` | Pantalla de alarma sobre el bloqueo |
| `FOREGROUND_SERVICE[_SPECIAL_USE]` | Servicio de reproducción |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Fiabilidad de las alarmas |

La app degrada con elegancia: sin permiso de alarmas exactas usa alarmas inexactas; sin permiso de
notificaciones la alarma sigue sonando (vía servicio), aunque el aviso visible se omite.

## 7. Almacenamiento persistente

Todos los datos viven en la base de datos Room local (`shiftmaster.db`). No hay backend ni
sincronización en red. `backup_rules.xml` y `data_extraction_rules.xml` incluyen la base de datos en
la copia de seguridad del sistema, de forma que los turnos se restauran al cambiar de dispositivo.
