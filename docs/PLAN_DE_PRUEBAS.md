# Plan de pruebas y validación de ShiftMaster

Este documento describe cómo verificar el correcto funcionamiento de ShiftMaster, con especial
atención al **requisito 6**: verificar las alarmas en distintos escenarios (dispositivo en reposo,
aplicación cerrada y modo ahorro de energía), validar la **precisión horaria** y garantizar una
**interfaz intuitiva y responsive** en diferentes tamaños de pantalla.

---

## 1. Objetivo y alcance

**Objetivo:** comprobar que la aplicación cumple los requisitos funcionales y técnicos y que las
alarmas son fiables en condiciones reales.

**Dentro del alcance:**
- CRUD de tipos de turno (nombre, horario, color).
- Asignación semanal, repetición recurrente y personalización por día.
- Configuración de alarma (aviso previo, repetición, vibración, tono, posposición).
- Disparo automático en segundo plano (reposo, app cerrada, ahorro de energía).
- Gestión de permisos y almacenamiento persistente.
- Interfaz responsive y fluida.

**Fuera del alcance:** publicación en tiendas, cuentas de usuario y sincronización en red (la app no
las tiene).

---

## 2. Entorno de pruebas

| Elemento | Valor |
| --- | --- |
| Versión probada | 1.0.0 (versionCode 1) |
| Variantes | `app-debug.apk` y `app-release.apk` |
| Android mínimo | 8.0 (API 26) |
| Android objetivo | 14 (API 34) |
| Instalación | `adb install -r ShiftMaster-1.0.0.apk` |

**Matriz de dispositivos recomendada**

| Tipo | Rango | Motivo |
| --- | --- | --- |
| Emulador ligero | API 26–27 | Verificar el mínimo soportado |
| Emulador moderno | API 33–34 | Permisos nuevos (notificaciones, alarmas exactas, FGS) |
| Móvil real | Pantalla < 720 dp | Diseño compacto y modo reposo real |
| Móvil/tablet real | Pantalla ≥ 720 dp | Rejilla semanal de 7 columnas |
| Fabricante agresivo | p. ej. Xiaomi/Huawei/Samsung | Prueba de ahorro de energía |

---

## 3. Herramientas de apoyo

```bash
# Ver registros de la app
adb logcat | findstr shiftmaster

# Simular modo reposo (Doze) de forma inmediata
adb shell dumpsys battery unplug
adb shell dumpsys deviceidle force-idle

# Salir del modo Doze
adb shell dumpsys deviceidle unforce

# Ver las alarmas registradas en el sistema
adb shell dumpsys alarm | findstr shiftmaster

# Cambiar la hora del dispositivo (prueba de precisión y reprogramación)
adb shell su 0 date 0101120025   # MMDDhhmmYY

# Ver el estado del permiso de alarmas exactas
adb shell dumpsys alarm | findstr exact
```

---

## 4. Casos de prueba funcionales

### 4.1 Configuración de turnos (requisito 1)

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| T-01 | Crear turno | Turnos → **+** → nombre, inicio/fin, color → Guardar | El turno aparece en la lista con su color y duración |
| T-02 | Validar nombre obligatorio | Guardar sin nombre | Se muestra «Introduce un nombre para el turno» y no se guarda |
| T-03 | Turno que cruza medianoche | Inicio 22:00, fin 06:00 → Guardar | Se muestra la duración y el aviso «termina al día siguiente» |
| T-04 | Editar turno | Abrir turno → cambiar horario/color → Guardar | Los cambios se reflejan en la lista y en el calendario |
| T-05 | Eliminar turno | Abrir turno → papelera → confirmar | El turno y sus asignaciones/alarmas desaparecen |
| T-06 | Persistencia | Crear turno → cerrar y reabrir la app | El turno sigue existiendo |

### 4.2 Asignación semanal (requisito 2)

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| A-01 | Asignar a un día | Calendario → **+** del día → elegir turno | El turno aparece en ese día con su color |
| A-02 | Repetición semanal | Asignar marcando «Repetir todas las semanas este día» | El turno aparece el mismo día en semanas siguientes con icono de repetición |
| A-03 | Patrón desde el editor | Marcar días de la semana en el editor de turno | Esos días se rellenan automáticamente cada semana |
| A-04 | Total de horas | Asignar varios turnos en la semana | La cabecera muestra el total correcto |
| A-05 | Navegación de semanas | Flechas ‹ › y botón **Hoy** | Cambia de semana y vuelve a la actual con la fecha resaltada |
| A-06 | Personalizar un día | Tocar turno → horario propio → Guardar | Solo ese día cambia de horario; el resto no |
| A-07 | Silenciar alarma un día | Tocar turno → silenciar | El turno se ve sin icono de alarma |
| A-08 | Quitar de un día | Tocar turno → Quitar del día | Se ofrece quitar también la repetición si aplica |
| A-09 | Conservar personalización | Personalizar un día y regenerar la semana | La personalización del día se conserva |

### 4.3 Sistema de alarmas (requisito 3)

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| S-01 | Aviso previo | Activar alarma en modo «X min antes» → Guardar | La vista previa y la hora de disparo coinciden con inicio − X |
| S-02 | Hora fija | Activar alarma en modo «Hora fija» → elegir hora | La alarma suena a esa hora, sin importar el inicio |
| S-03 | Tono personalizado | *Elegir tono* → seleccionar → Probar alarma | La prueba usa el tono elegido |
| S-04 | Solo vibración | Desactivar «Tono de alerta» → Probar alarma | Suena solo con vibración |
| S-05 | Vibración | Desactivar «Vibrar» → Probar alarma | No hay vibración |
| S-06 | Posposición | Configurar posposición a N min → probar | El botón «Posponer N min» aparece con ese valor |

---

## 5. Casos de disparo automático (requisito 4 y 6)

Para cada escenario: configurar una alarma con disparo a **2–3 minutos** de la hora actual, aplicar
el escenario y **esperar sin tocar el teléfono**.

### 5.1 Aplicación cerrada

| ID | Escenario | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| B-01 | App cerrada | Asignar turno con alarma → cerrar desde recientes | La alarma suena a la hora exacta |
| B-02 | App en segundo plano | Dejar la app en segundo plano y bloquear | La alarma suena y muestra la pantalla completa |

### 5.2 Dispositivo en reposo (Doze)

| ID | Escenario | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| D-01 | Pantalla apagada | Bloquear el teléfono y esperar | La alarma enciende la pantalla y suena |
| D-02 | Doze forzado | `dumpsys battery unplug` + `deviceidle force-idle` → esperar | La alarma despierta el dispositivo y suena a la hora prevista |
| D-03 | Bloqueo de pantalla | Alarma con pantalla bloqueada | Se muestra sobre el bloqueo con «Detener» y «Posponer» |

### 5.3 Modo ahorro de energía

| ID | Escenario | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| P-01 | Ahorro de energía del sistema | Activar el ahorro de energía → esperar | La alarma suena (con exención de batería concedida) |
| P-02 | Sin exención de batería | Denegar *Optimización de batería* → esperar | La app avisa; la alarma puede retrasarse (comportamiento documentado) |
| P-03 | Restricción de fabricante | Activar restricciones agresivas del fabricante | Tras permitir la app, la alarma suena a la hora |

### 5.4 Acciones y reprogramación

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| R-01 | Detener | Pulsar **Detener** | El sonido y la vibración paran; desaparece la notificación |
| R-02 | Posponer | Pulsar **Posponer N min** | La alarma vuelve a sonar en N minutos |
| R-03 | Reinicio del dispositivo | Reiniciar el teléfono → esperar la alarma | `BootReceiver` reprograma y la alarma suena |
| R-04 | Cambio de hora/zona | Cambiar la hora del sistema | Las alarmas se reprograman y siguen siendo coherentes |
| R-05 | Reprogramación manual | Ajustes → **Reprogramar todas las alarmas** | Se muestra «Se han reprogramado N alarmas» |

---

## 6. Validación de la precisión horaria

**Objetivo:** confirmar que la diferencia entre la hora prevista y la real es mínima (±1 minuto) con
el permiso de alarmas exactas concedido.

**Método:**
1. Crear un turno cuya alarma dispare a `H` (p. ej. 2 minutos desde ahora).
2. Registrar la hora de disparo real con `adb logcat` o cronómetro.
3. Repetir 5 veces y calcular la desviación media.

**Criterio de aceptación:**

| Permiso de alarmas exactas | Desviación máxima aceptable |
| --- | --- |
| Concedido | ≤ 1 minuto |
| No concedido | Se documenta que puede alcanzar varios minutos (comportamiento del sistema) |

Verificación adicional: en **Ajustes → Próximas alarmas**, la hora mostrada debe coincidir con la
hora de disparo configurada.

---

## 7. Gestión de permisos y persistencia (requisito 5)

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| M-01 | Notificaciones denegadas | Denegar el permiso → provocar alarma | La alarma suena; el aviso visible se omite (sin errores) |
| M-02 | Alarmas exactas | Conceder en Ajustes → comprobar calendario | Desaparece el aviso rojo del calendario |
| M-03 | Estado de permisos | Abrir Ajustes | Cada permiso muestra «Concedido»/«No concedido» correctamente |
| M-04 | Enlace a ajustes | Pulsar el botón de un permiso | Se abre la pantalla del sistema correspondiente |
| M-05 | Revalidación | Conceder un permiso en el sistema y volver | El estado se actualiza al volver a la app |
| M-06 | Almacenamiento local | Cerrar y reabrir tras varios cambios | Turnos, asignaciones y alarmas se conservan |
| M-07 | Borrar todos los datos | Ajustes → Borrar todos los datos → confirmar | Se elimina todo; las alarmas programadas se cancelan |

---

## 8. Interfaz y experiencia de usuario (requisito 6)

| ID | Caso | Pasos | Resultado esperado |
| --- | --- | --- | --- |
| U-01 | Diseño compacto | Abrir en pantalla < 720 dp | Lista vertical de días legible, sin recortes |
| U-02 | Diseño ancho | Abrir en pantalla ≥ 720 dp o rotar a horizontal | Rejilla de 7 columnas bien distribuida |
| U-03 | Tema claro/oscuro | Cambiar el tema del sistema | La app se adapta y mantiene contraste |
| U-04 | Tamaños de fuente | Aumentar el tamaño de fuente del sistema | Los textos escalan sin romper el diseño |
| U-05 | Fluidez | Navegar entre pestañas y semanas | Sin bloqueos; transiciones fluidas |
| U-06 | Estados vacíos | Abrir con datos vacíos | Se muestran mensajes de ayuda («Crea un tipo de turno…») |
| U-07 | Diálogos | Abrir selector de hora, panel de asignación y confirmaciones | Se muestran y cierran correctamente |
| U-08 | Sin conexión | Activar modo avión | La app funciona con normalidad |

---

## 9. Pruebas de regresión derivadas de errores corregidos

| ID | Caso | Resultado esperado |
| --- | --- | --- |
| G-01 | Construcción *release* | `assembleRelease` finaliza sin errores de lint bloqueantes |
| G-02 | Copia de seguridad | El sistema puede hacer copia de la base de datos sin errores |
| G-03 | Arranque tras actualización | `MY_PACKAGE_REPLACED` reprograma las alarmas |

---

## 10. Criterios de aceptación (salida)

La versión se considera **apta** cuando:

1. Todos los casos de las secciones 4 a 8 tienen resultado **esperado**, en al menos:
   - un dispositivo API 26–27,
   - un dispositivo API 33–34,
   - un dispositivo de pantalla < 720 dp y otro ≥ 720 dp.
2. Las alarmas suenan correctamente **con la app cerrada, en reposo y en ahorro de energía**
   (secciones 5.1–5.3), con el permiso de alarmas exactas y la exención de batería concedidos.
3. La **precisión horaria** cumple el criterio de la sección 6 (±1 min con alarmas exactas).
4. No existen fallos críticos abiertos ni cierres inesperados durante las pruebas.

---

## 11. Registro de resultados

Plantilla para documentar la ejecución:

| ID | Dispositivo / API | Fecha | Resultado (OK/KO) | Observaciones |
| --- | --- | --- | --- | --- |
| T-01 |  |  |  |  |
| A-02 |  |  |  |  |
| D-02 |  |  |  |  |
| P-01 |  |  |  |  |

> Guarda las evidencias (capturas, salida de `adb logcat`) junto con este documento para la entrega.
