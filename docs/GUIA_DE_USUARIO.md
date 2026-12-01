# Guía de uso de ShiftMaster

Guía para el usuario final de **ShiftMaster**, un calendario de gestión de turnos laborales con
alarmas fiables. Toda la información se guarda **en el propio dispositivo** y la aplicación funciona
**sin conexión**.

- **Versión:** 1.0.0
- **Compatibilidad:** Android 8.0 (API 26) o superior, hasta Android 14 (API 34)

---

## 1. Qué hace la aplicación

- Crear tus **tipos de turno** (Mañana, Tarde, Noche…) con su horario y color.
- **Asignarlos a los días** en un calendario semanal, con **repetición semanal** automática.
- Configurar una **alarma por turno** (aviso previo, tono, vibración, posposición).
- Recibir la alarma **a la hora exacta**, aunque la app esté cerrada o el teléfono en reposo.

La app se organiza en tres pestañas, siempre accesibles desde la barra inferior:

| Pestaña | Para qué sirve |
| --- | --- |
| **Calendario** | Ver la semana y asignar turnos a cada día |
| **Turnos** | Crear y editar los tipos de turno |
| **Ajustes** | Permisos, alarmas programadas y datos |

---

## 2. Instalación

1. Copia el archivo **`ShiftMaster-1.0.0.apk`** al teléfono (o conéctalo por USB).
2. Ábrelo desde el teléfono (por ejemplo, con el gestor de archivos).
3. Si el sistema lo pide, **permite instalar aplicaciones de esta fuente** (Ajustes → Seguridad →
   *Instalar apps desconocidas*), ya que el APK no viene de Google Play.
4. Pulsa **Instalar** y abre la aplicación.

> También puedes instalar por cable con: `adb install -r ShiftMaster-1.0.0.apk`

---

## 3. Primeros pasos: concede los permisos

La primera vez que abras la app, Android te pedirá el permiso de **notificaciones**. Acéptalo.

Después ve a la pestaña **Ajustes** y revisa la sección **Permisos y fiabilidad**. Cada fila muestra
si el permiso está *Concedido* o *No concedido* y un botón para concederlo o abrir los ajustes del
sistema:

| Permiso | Para qué sirve | Recomendación |
| --- | --- | --- |
| **Notificaciones** | Mostrar el aviso cuando suena la alarma | Conceder |
| **Alarmas exactas** | Que la alarma suene a la hora exacta, incluso en reposo | Conceder |
| **Optimización de batería** | Evitar que el sistema retrase las alarmas | Desactivarla para ShiftMaster |

> **Importante:** sin *Alarmas exactas* la alarma sonará con unos minutos de margen. Sin desactivar la
> *Optimización de batería*, algunos fabricantes (Xiaomi, Huawei, Samsung…) pueden retrasar o silenciar
> las alarmas aunque la app esté configurada correctamente.

Si falta el permiso de alarmas exactas, el calendario mostrará un **aviso rojo** con un botón
**Conceder** para resolverlo sin salir de la pantalla.

---

## 4. Crear un tipo de turno

1. Abre la pestaña **Turnos** y pulsa el botón **+** (esquina inferior derecha).
2. Rellena el formulario:
   - **Nombre del turno**: por ejemplo *Mañana*, *Tarde* o *Noche*.
   - **Hora de inicio** y **Hora de fin**: toca cada campo para elegir la hora. Debajo verás la
     **duración**. Si el fin es anterior al inicio, se indica *«termina al día siguiente»* (turnos
     que cruzan la medianoche).
   - **Color distintivo**: elige uno de la paleta; se usará para identificar el turno en el
     calendario.
3. Pulsa **Guardar**.

Para **editar** un turno, tócalo en la lista. Para **eliminarlo**, ábrelo y usa el icono de papelera
de la barra superior (se pedirá confirmación). Al borrar un turno se eliminan también sus
asignaciones y alarmas.

---

## 5. Configurar la alarma de un turno

Dentro del editor de turno, activa **«Activar alarma para este turno»**. Aparecen las opciones:

- **Momento del aviso**
  - *Minutos antes del inicio*: la alarma suena **X minutos antes** de la hora de inicio del turno
    (0, 5, 10, 15, 30 o 60). Es el modo recomendado para «ir a trabajar».
  - *Hora fija*: la alarma suena siempre a **una hora concreta** que elijas, sin importar cuándo
    empiece el turno.
  - Debajo se muestra una **vista previa** (*«La alarma sonará a las 07:30»*).
- **Tono de alerta**: actívalo para elegir el sonido con *Elegir tono* (usa el selector de tonos del
  sistema). Si lo desactivas, la alerta será **solo por vibración**.
- **Vibrar**: activa o desactiva la vibración.
- **Posponer (minutos)**: cuánto tiempo se repetirá la alarma al pulsar *Posponer* (0, 5, 10, 15,
  20 o 30).
- **Probar alarma**: lanza una alarma de prueba en 3 segundos para verificar sonido y vibración.

En la sección **«Repetición semanal»** marca los **días de la semana** en los que este turno se
asignará automáticamente (por ejemplo, de lunes a viernes). Cada día marcado se rellenará solo en el
calendario cada semana.

---

## 6. Asignar turnos en el calendario

Abre la pestaña **Calendario**:

- En la cabecera verás el periodo visible y el **total de horas** (de la semana o del mes).
- Usa las flechas **‹** y **›** para moverte entre semanas o meses, o el botón **Hoy** para volver
  a la fecha actual.

### Vista semanal o mensual

En la barra superior del calendario elige el modo con el selector **Semana / Mes**:

- **Semana**: muestra los siete días. El aspecto cambia según el tamaño de la pantalla:
  - **Móvil en vertical**: una lista de días (tarjetas).
  - **Pantalla ancha o móvil en horizontal** (tabletas, ≥ 720 dp): una rejilla de los **7 días**.
- **Mes**: muestra la **cuadrícula del mes** completa (lunes a domingo). Cada día resume sus turnos
  con barras de color; si hay más de tres se indica con «+N».

### Modo pintar (asignar varios días rápidamente)

El botón **Pintar** activa el modo de pintado:

1. Activa **Pintar** y elige el turno que quieres aplicar en la paleta que aparece.
2. Toca cada día que tenga ese turno: se asigna al instante, sin abrir paneles.
3. Si un día ya tenía ese turno, tocarlo de nuevo **se lo quita**.
4. Vuelve a pulsar **Pintar** para salir del modo y recuperar la asignación día a día.

### Añadir un turno a un día (modo normal)

1. Toca el día que quieras (o su botón **+**).
2. En el panel inferior elige el **turno** que quieres asignar.
3. Si quieres que ese día se repita todas las semanas, marca **«Repetir todas las semanas este
   día»**.
4. El turno aparece en el día con su color; un icono de **repetición** indica que forma parte de una
   serie semanal y un icono de **alarma** que ese día sonará.

### Ver, personalizar o quitar un turno de un día

Toca el turno ya asignado para abrir sus **opciones**:

- **Personalizar horario de este día**: usar un horario distinto al habitual solo para ese día.
- **Silenciar la alarma este día** (o reactivarla): el turno se muestra pero no suena.
- **Nota**: una descripción para ese día (por ejemplo, «cambio de compañero»).
- **Quitar del día**: elimina el turno de ese día. Si el día forma parte de una repetición semanal,
  se preguntará si quieres **quitar también la repetición semanal**.

> Las personalizaciones de un día concreto **se conservan** aunque cambies la repetición semanal.

---

## 7. Cuando suena la alarma

A la hora configurada, la alarma:

1. Suena en bucle con el tono elegido y **vibra** según tu configuración.
2. Muestra una **pantalla a pantalla completa sobre el bloqueo**, con el nombre del turno y su
   horario.
3. Ofrece dos acciones:
   - **Detener**: apaga la alarma.
   - **Posponer N min**: la apaga y la vuelve a programar dentro de N minutos.

Verás también una **notificación** con las mismas acciones por si la pantalla estaba apagada.

---

## 8. Ajustes

En la pestaña **Ajustes** encontrarás:

- **Permisos y fiabilidad**: estado y acceso directo a los tres permisos clave (sección 3).
- **Programación de alarmas**: cuántas alarmas hay programadas y un botón
  **Reprogramar todas las alarmas**, útil si cambias la hora del sistema o sospechas que falta alguna.
- **Próximas alarmas**: la lista de los siguientes avisos con su fecha, turno y hora de disparo.
- **Datos → Borrar todos los datos**: elimina turnos, asignaciones y alarmas (con confirmación). Esta
  acción no se puede deshacer.
- **Acerca de**: versión instalada.

---

## 9. Preguntas frecuentes

**La alarma no suena o llega tarde**
1. Comprueba en **Ajustes → Permisos y fiabilidad** que *Notificaciones* y *Alarmas exactas* están
   **Concedidos** y que la *Optimización de batería* está **desactivada** para ShiftMaster.
2. Revisa que el turno esté **asignado a ese día** y que su alarma esté **activada** y no
   **silenciada** ese día.
3. Revisa la lista de **Próximas alarmas**: si el turno no aparece, pulsa **Reprogramar todas las
   alarmas**.

**No suena el sonido pero sí vibra**
El tono puede haber quedado en «solo vibración». En el editor del turno, activa **Tono de alerta** y
elige uno con **Elegir tono**.

**¿Se pierde todo si reinicio el teléfono?**
No. Los datos se guardan en el dispositivo y las alarmas **se reprograman automáticamente** tras un
reinicio, un cambio de hora o una actualización de la app.

**¿Necesita internet o una cuenta?**
No. ShiftMaster funciona **100 % sin conexión**, sin cuentas ni servidores.

**¿Puedo instalarla en Android 7?**
No. Requiere **Android 8.0 (API 26)** o superior.

---

## 10. Privacidad y datos

- Toda la información (turnos, asignaciones y alarmas) se almacena **localmente** en una base de datos
  del propio dispositivo. No se envía a ningún servidor.
- El sistema puede **incluir esos datos en la copia de seguridad** del teléfono (según tu
  configuración de Android), lo que permite restaurarlos al cambiar de dispositivo.
- Puedes borrar todo en cualquier momento desde **Ajustes → Datos → Borrar todos los datos**.
