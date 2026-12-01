# ShiftMaster

Aplicación Android nativa que funciona como **calendario de gestión de turnos laborales** con
**alarmas fiables en segundo plano**. Todo el almacenamiento es **local** (Room/SQLite) y la app
funciona **sin conexión**.

- **Paquete:** `com.shiftmaster.app`
- **Versión:** 1.0.0 (versionCode 1)
- **Compatibilidad:** Android 8.0 (API 26) o superior (compilada y dirigida a Android 16 / API 36)
- **Stack:** Kotlin 2.0.20 · Jetpack Compose · Material 3 · Room · WorkManager

## Características

1. **Configuración de turnos** — creación, edición y borrado de tipos de turno con nombre, hora de
   inicio y fin personalizadas (incluidos turnos que cruzan medianoche) y color distintivo.
2. **Calendario semanal o mensual** — cambia entre vista de semana y de mes. En la vista mensual,
   cada día con turno se pinta completo con el color de su turno y muestra su nombre.
3. **Asignación de turnos** — asigna un turno a un día concreto desde el panel de detalle, o usa el
   **modo «Pintar»**: eliges un turno y tocas los días para asignarlo rápidamente.
4. **Patrones recurrentes** — repetición semanal automática, con personalización por día individual
   (horario propio, nota, silencio puntual).
5. **Sistema de alarmas** — alarma por turno con vibración, tono configurable, modo «X minutos antes
   del inicio» o «hora fija» y tiempo de posposición.
6. **Activación automática** — `AlarmManager.setExactAndAllowWhileIdle` + `ForegroundService` de
   reproducción, con reprogramación diaria vía `WorkManager` y tras reinicio (`BOOT_COMPLETED`).
7. **Gestión de permisos** — notificaciones, alarmas exactas y batería, con explicación en *Ajustes*.

## Capturas / demo

<img width="1011" height="2048" alt="image" src="https://github.com/user-attachments/assets/4964c6a7-6609-4577-94df-759da2ca5262" />


## Estructura del proyecto

```
app/src/main/java/com/shiftmaster/app/
├── ShiftMasterApplication.kt      # Punto de composición de dependencias (inyección manual)
├── data/                          # Room: entidades, DAO, base de datos y repositorio
│   ├── ShiftType.kt               # Tipo de turno (horario, color, alarma)
│   ├── ShiftAssignment.kt         # Turno asignado a un día concreto
│   ├── WeeklyPattern.kt           # Patrón de repetición semanal
│   ├── ShiftDao.kt                # Consultas (Flow + suspend)
│   ├── ShiftDatabase.kt           # Instancia única de Room
│   └── ShiftRepository.kt         # Única fuente de verdad
├── alarm/                         # Motor de alarmas
│   ├── AlarmPlanner.kt            # Cálculo puro del plan de alarmas
│   ├── AlarmScheduler.kt          # Programación/cancelación en AlarmManager
│   ├── AlarmReceiver.kt           # Entrada de las alarmas del sistema
│   ├── AlarmService.kt            # Foreground service que suena y vibra
│   ├── AlarmNotifications.kt      # Canales y notificación de alarma
│   ├── AlarmPayload.kt            # Datos serializados al receiver/servicio
│   ├── AlarmCoordinator.kt        # Orquesta materialización + reprogramación
│   ├── AlarmRescheduleWorker.kt   # WorkManager: mantenimiento periódico
│   └── BootReceiver.kt            # Reinicio, cambio de hora y actualización
├── ui/                            # Jetpack Compose
│   ├── MainActivity.kt            # Activity única + NavigationBar + NavHost
│   ├── ShiftMasterViewModel.kt    # Estado y acciones de la UI
│   ├── calendar/                  # Calendario semanal/mensual y diálogos de asignación
│   ├── shifts/                    # Lista y editor de turnos
│   ├── settings/                  # Ajustes, permisos y próximas alarmas
│   ├── alarm/AlarmActivity.kt     # Pantalla de alarma a pantalla completa
│   ├── components/                # Componentes reutilizables
│   └── theme/                     # Tema Material 3
└── util/                          # Fechas, paleta de colores y accesos al sistema
```

## Compilar

### Requisitos
- **JDK 17**
- **Android SDK** con *platform* 36 y *build-tools* 36.0.0
- Gradle se descarga automáticamente mediante el wrapper incluido (Gradle 8.9)

### APK (instalación manual)

```bash
# APK de depuración (más grande, sin ofuscación)
./gradlew :app:assembleDebug

# APK de release (ofuscado, recursos reducidos y firmado)
./gradlew :app:assembleRelease
```

| Variante | Ruta |
| --- | --- |
| Debug   | `app/build/outputs/apk/debug/app-debug.apk` |
| Release | `app/build/outputs/apk/release/app-release.apk` |

Instalar en un dispositivo conectado por ADB:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

### AAB (Google Play)

```bash
./gradlew :app:bundleRelease
```

Salida: `app/build/outputs/bundle/release/app-release.aab`.

## Firma de release

El APK/AAB de release se firma con un **keystore propio**. La configuración está en
`app/build.gradle.kts` y lee las credenciales de `keystore.properties` (que **no** se sube al
repositorio). Estructura del archivo:

```properties
storeFile=keystore/shiftmaster-release.jks
storePassword=********
keyAlias=shiftmaster
keyPassword=********
```

> ⚠️ **Guarda `keystore/shiftmaster-release.jks` y las credenciales en un lugar seguro y privado.**
> Sin ellos no podrás publicar futuras actualizaciones. Nunca los subas a GitHub.

Crear un keystore nuevo (solo la primera vez):

```bash
keytool -genkeypair -v -keystore keystore/shiftmaster-release.jks \
  -alias shiftmaster -keyalg RSA -keysize 2048 -validity 10000
```

## Permisos

La app solicita los siguientes permisos, explicados al usuario en la pantalla de *Ajustes*:

| Permiso | Para qué |
| --- | --- |
| `POST_NOTIFICATIONS` (Android 13+) | Mostrar el aviso de alarma |
| `SCHEDULE_EXACT_ALARM` (Android 12+) | Alarmas a la hora exacta (incluso en reposo) |
| `RECEIVE_BOOT_COMPLETED` | Reprogramar alarmas tras reiniciar |
| `VIBRATE`, `WAKE_LOCK` | Vibración y mantener la CPU activa al sonar |
| `USE_FULL_SCREEN_INTENT` | Pantalla de alarma sobre el bloqueo |
| `FOREGROUND_SERVICE[_SPECIAL_USE]` | Servicio que reproduce la alarma |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Evitar retrasos por el ahorro de energía |

## Documentación

- [Arquitectura](docs/ARQUITECTURA.md)
- [Guía de uso](docs/GUIA_DE_USUARIO.md)
- [Plan de pruebas](docs/PLAN_DE_PRUEBAS.md)

## Contribuir

Las contribuciones son bienvenidas. Como el proyecto es software libre, puedes hacer *fork*,
enviar *commits* y proponer cambios mediante *pull request*, siempre que se respete la licencia.

1. Haz un *fork* del repositorio.
2. Crea una rama: `git checkout -b mejora/mi-cambio`.
3. Realiza tus cambios y añade pruebas cuando proceda.
4. Envía un *pull request* describiendo la mejora.

## Licencia

Este proyecto se distribuye bajo la **GNU General Public License v3.0 (GPL-3.0)** — ver el archivo
[LICENSE](LICENSE) para el texto completo.

Es una licencia **copyleft**: puedes usar, estudiar, modificar y redistribuir el código libremente
(incluyendo el envío de *commits* y cambios), **siempre que cualquier versión modificada o derivada
se siga distribuyendo como software libre y de código abierto bajo la misma licencia GPL-3.0**, con
su código fuente disponible.

Copyright (C) 2026 ShiftMaster y colaboradores.
