# Manual de usuario · AquaFiles

**AquaFiles** es la plataforma de AquaChile para publicar ofertas laborales, recibir postulaciones con CV y llevar el proceso de selección y evaluación psicolaboral en un solo lugar.

> Todas las personas, RUT, correos y documentos de este manual son **ficticios**.

## Contenido

1. [Acceso a la plataforma](#1-acceso-a-la-plataforma)
2. [Portal público de empleos (postulantes)](#2-portal-público-de-empleos-postulantes)
3. [Consultar mi postulación](#3-consultar-mi-postulación)
4. [Inicio de sesión del personal](#4-inicio-de-sesión-del-personal)
5. [Analista de Reclutamiento](#5-analista-de-reclutamiento)
6. [Profesional Evaluador](#6-profesional-evaluador)
7. [Jefatura](#7-jefatura)
8. [Preguntas frecuentes](#8-preguntas-frecuentes)

---

## 1. Acceso a la plataforma

Al entrar se ven tres opciones:

| Opción | Para quién | ¿Necesita cuenta? |
| :--- | :--- | :---: |
| **Ofertas laborales** | Cualquier persona que quiera postular | No |
| **Postulante / Candidato** | Quien ya postuló y quiere ver su estado | No (usa su RUT) |
| **Personal AquaChile** | Analistas de reclutamiento, profesionales evaluadores y jefatura | Sí |

![Pantalla de inicio](manual/01_inicio.png)

---

## 2. Portal público de empleos (postulantes)

### 2.1 Buscar ofertas

En **Ofertas laborales** (o el menú **Empleos**) aparecen solo las ofertas publicadas por AquaChile. Puedes:

- Escribir una palabra clave (por ejemplo, "técnico") y presionar **Buscar**.
- Filtrar por **categoría** con los botones (Operaciones, Producción, Personas).
- Filtrar por **modalidad** (presencial, híbrida o remota).

![Portal de ofertas](manual/02_portal_ofertas.png)

En el celular, las ofertas se muestran una debajo de otra:

<img src="manual/15_portal_celular.png" alt="Portal en el celular" width="260" />

### 2.2 Ver el detalle

Presiona **Ver detalle** para ver toda la información: descripción, funciones, requisitos, beneficios, sueldo, cupos, modalidad y fecha de publicación.

![Detalle de una oferta](manual/03_detalle_oferta.png)

### 2.3 Postular

1. Presiona **Postular**.
2. Completa nombre, RUT, correo, teléfono y centro de costos. El cargo, la categoría y la ubicación se toman de la oferta.
3. Adjunta tu CV (**PDF o Word, máximo 5 MB**).
4. Presiona **Enviar postulación**.

Si falta un dato o está mal escrito, el formulario lo marca en rojo y no se envía:

![Validaciones del formulario](manual/04_formulario_validaciones.png)

Al enviarla aparece **"¡Postulación enviada!"**. Tu CV queda guardado de forma privada; solo lo ve el personal autorizado.

> Cada RUT puede tener **una** postulación activa. Si vuelves a postular con el mismo RUT, el sistema te avisará.

---

## 3. Consultar mi postulación

1. En el inicio, elige **Postulante / Candidato**.
2. Escribe tu RUT y presiona **Consultar**.

Verás el estado general de tu proceso: **En revisión técnica → Agendado → Proceso finalizado**, y la fecha de tu entrevista cuando esté agendada.

![Consulta por RUT](manual/05_consulta_rut.png)

> El postulante **no** ve las observaciones internas, las decisiones técnicas ni los criterios de evaluación.

---

## 4. Inicio de sesión del personal

1. En el inicio, elige **Personal AquaChile**.
2. Escribe tu usuario y contraseña y presiona **Ingresar**. Las cuentas internas deben tener un correo corporativo `@aquachile.cl`; el login conserva el usuario y la contraseña.

En **Acceso corporativo (simulado)** puedes seleccionar una cuenta de prueba para completar el usuario. Debes escribir la contraseña y presionar **Ingresar**: el servidor verifica las credenciales y entrega el JWT. Esta opción **no se conecta a Microsoft Entra ID** ni representa autenticación real con Microsoft.

**Usuarios de prueba (ficticios):**

| Usuario | Contraseña | Nombre | Rol |
| :--- | :--- | :--- | :--- |
| `analista` | `aqua123` | Rosa Martínez | Analista de Reclutamiento |
| `evaluador` | `aqua123` | Luis Herrera | Profesional Evaluador |
| `evaluadora` | `aqua123` | Andrea Vidal | Profesional Evaluador |
| `jefatura` | `aqua123` | Carolina Fuentes | Jefatura (solo consulta) |

Si la contraseña es incorrecta, aparece un aviso:

![Error de inicio de sesión](manual/07_login_error.png)

Si alguien intenta abrir una pantalla interna sin iniciar sesión (o con un rol que no corresponde), ve **"Acceso restringido"**. La misma protección existe en el servidor: aunque alguien escriba la dirección a mano, la API responde 401 o 403.

![Acceso restringido](manual/06_acceso_restringido.png)

Para salir, presiona **Cerrar sesión** en el menú.

### Guía contextual

Al entrar por primera vez con una cuenta interna aparece una guía breve con pasos correspondientes a su rol. Usa **Siguiente** y **Anterior**, o cierra la guía; la aplicación recuerda que ya la viste para esa cuenta y rol. Para abrirla otra vez, presiona **Ver tutorial** en el menú. La guía de demostración tampoco habilita funciones de Microsoft Entra ID.

---

## 5. Analista de Reclutamiento

El menú del analista tiene **Reclutamiento**, **Ofertas** y **Dashboard**.

### 5.1 Panel de Reclutamiento

Muestra los indicadores, las postulaciones recientes y la tabla de solicitudes. Puedes buscar por nombre, RUT, cargo o ubicación, y filtrar por estado y centro de costos.

![Panel de Reclutamiento](manual/08_panel_reclutamiento.png)

Con **+ Nueva solicitud** el analista registra a un candidato directamente (por ejemplo, una derivación interna).

### 5.2 Ficha del candidato

Al seleccionar una fila se abre la ficha del candidato. Desde ahí puedes:

- **Editar datos** (cargo, ubicación, centro de costos).
- **Descargar el CV.** Se muestra la carpeta privada donde quedó guardado (`nombre-del-postulante-ID`).
- Escribir y **guardar observaciones técnicas**. El evaluador las verá.
- **Aprobar** o **rechazar** la etapa técnica.
- **Derivar al evaluador.** Primero eliges el **profesional responsable**; el botón se habilita solo cuando hay uno seleccionado.

![Ficha del candidato con CV](manual/09_ficha_candidato_cv.png)

### 5.3 Tablero Kanban

En **Reclutamiento**, la pestaña **Kanban** muestra todas las solicitudes en tres columnas, las mismas etapas que usa el dashboard:

| Columna | Qué candidatos están ahí |
| :--- | :--- |
| **Pendiente** | En revisión técnica, todavía sin decisión |
| **En proceso** | Aprobados, derivados al evaluador o con entrevista agendada |
| **Finalizada** | Proceso finalizado o postulación rechazada |

Cada tarjeta muestra el **nombre**, el **cargo**, el **responsable** y **cuántos días lleva en su estado actual**. Desde la tarjeta puedes avanzar el proceso sin abrir la ficha:

- En **Pendiente**: **Aprobar** o **Rechazar**. Al rechazar, el postulante recibe un correo respetuoso que no revela detalles de la evaluación.
- En **En proceso**, si el candidato está aprobado: elige el **Evaluador responsable** y presiona **Derivar al evaluador**. El botón solo se habilita cuando hay un responsable elegido.

![Tablero Kanban](manual/21_kanban.png)

Los cambios quedan guardados en el servidor y la tarjeta pasa a su nueva columna. El sistema respeta el orden del proceso: si un cambio no está permitido (por ejemplo, saltarse una etapa), la tarjeta no se mueve y aparece un aviso. La entrevista, el informe y el cierre los registra el **evaluador** desde su propio panel.

### 5.4 Bitácora del candidato

En la ficha del candidato, la pestaña **Bitácora** muestra el historial del proceso, del más reciente al más antiguo. Cada registro indica:

- la **acción** (cambio de estado o derivación);
- el **estado anterior y el nuevo**;
- el **responsable asignado**, cuando corresponde;
- **quién** hizo el cambio y **cuándo**.

![Bitácora del candidato](manual/22_bitacora.png)

La bitácora se escribe sola con cada acción del analista o del evaluador y **no se puede editar**: sirve para saber quién hizo qué y cuándo, y para revisar los plazos de cada caso.

### 5.5 Apoyo de IA (Groq)

En la ficha del candidato, **Analizar CV con IA** le pide a la IA una sugerencia:

- **Puntuación orientativa** de 0 a 100 de qué tan bien calza el CV con el cargo.
- **Requisitos del cargo**, cada uno marcado como ✅ cumple, ⚠️ en parte o ❌ no cumple / sin información.
- **Fortalezas** y **brechas** (información que falta o no se cumple).
- **Preguntas sugeridas** para la entrevista.
- **Criterios** usados para llegar al puntaje (en "Criterios usados por la IA").

<img src="manual/17_apoyo_ia.png" alt="Apoyo de IA" width="300" />

> ⚠️ La IA **no decide**: no aprueba, rechaza ni deriva. Es una ayuda que puede equivocarse; siempre revisa el CV y toma la decisión con los botones de la ficha. A la IA se le envía el texto del CV **sin nombre, RUT, correo ni teléfono**. Solo se lee el texto de CV en PDF.

### 5.6 Ofertas laborales

En **Ofertas** se administran las ofertas del portal:

| Acción | Cómo |
| :--- | :--- |
| Crear | **+ Nueva oferta**. La oferta queda como **Borrador** |
| Editar | Ícono ✏️ |
| Publicar | **Publicar**. La oferta aparece en el portal con la fecha del día |
| Despublicar | **Despublicar**. Deja de verse en el portal, pero conserva sus postulaciones |
| Cerrar | Primero despublica; luego elige **Cerrar oferta** y registra el motivo. La oferta queda cerrada y no acepta nuevas postulaciones |
| Eliminar | Ícono 🗑️. Solo si la oferta no tiene postulaciones; si tiene, se debe despublicar |

![Administración de ofertas](manual/10_ofertas_admin.png)

Cada oferta registra: cargo, categoría, ubicación, modalidad, cupos, sueldo mínimo y máximo, descripción, funciones, requisitos y beneficios.

![Formulario de nueva oferta](manual/11_nueva_oferta.png)

### 5.7 Dashboard

Resume el proceso con los estados de referencia **Pendiente**, **En proceso** y **Finalizada**, la cantidad por familia de cargo y por ubicación, los tiempos promedio y el responsable de cada solicitud.

También muestra el **historial de las últimas 100 notificaciones**, con fecha, destinatario, evento y resultado. Si un correo no pudo enviarse, aparece como **Error** con el detalle disponible; esto no detiene la postulación ni el avance del proceso. El postulante recibe correo cuando se recibe su postulación, cuando avanza a entrevista, cuando se agenda o reprograma la entrevista, cuando el proceso se cierra y, si no continúa, un mensaje respetuoso de rechazo. Los correos se habilitan cuando el backend tiene configurados Resend y un remitente verificado. El CV nunca se adjunta a estos mensajes.

![Dashboard](manual/12_dashboard.png)

---

## 6. Profesional Evaluador

El evaluador ve **solo** los candidatos derivados. No puede modificar la calificación técnica ni eliminar candidatos.

### 6.1 Agendar la entrevista

1. Selecciona al candidato en **Candidatos derivados**.
2. Revisa su CV (botón **Descargar**) y las observaciones del analista.
3. Si corresponde, registra la transcripción de la entrevista en la carpeta del candidato. Marca la autorización del candidato y sube un PDF, DOCX o TXT; solo el evaluador asignado puede hacerlo.
4. Elige la **Fecha de entrevista**. El estado pasa a **Agendado** y el postulante verá la fecha.
5. En **Google Calendar y Meet**, ajusta la **hora** y los **participantes** (correos separados por coma; parte con el correo del candidato) y presiona **Crear evento con Google Meet**. Google pedirá permiso a tu cuenta, creará la reunión de 30 minutos con enlace de Meet y enviará la invitación a todos los participantes.
6. La entrevista queda **guardada en AquaFiles** como una **reserva**: con su fecha y hora, los invitados, el estado (**Agendada**) y los enlaces **Ver en Google Calendar** y **Entrar a Google Meet**. Si la hora elegida cae otro día, la fecha de la ficha se actualiza sola.

![Evaluación con Google Calendar](manual/13_evaluacion_google_calendar.png)

> Si Google crea el evento pero AquaFiles no puede guardarlo, aparece un aviso. En ese caso, revisa el evento en tu Google Calendar antes de volver a intentarlo, para no duplicarlo.

### 6.2 Reprogramar la entrevista

Cuando la entrevista ya tiene reserva, el bloque **Google Calendar y Meet** la muestra y cambia el botón por **Reprogramar entrevista**:

1. Cambia la **fecha y hora** (y, si hace falta, los participantes).
2. Presiona **Reprogramar entrevista**. Google mueve **el mismo evento** y avisa a los invitados; no se crea uno nuevo.
3. La reserva queda como **Reprogramada**, la fecha de la evaluación se actualiza y el candidato recibe un correo con la nueva fecha.

![Reserva reprogramada](manual/20_reserva_reprogramar.png)

> Cada candidato tiene una sola reserva. Para cambiar la entrevista, siempre usa **Reprogramar** en lugar de crear otro evento.

### 6.3 Registrar la evaluación y cerrar el proceso

1. Elige el **Resultado** (Recomendable, Recomendable con observaciones o No recomendable) y escribe las observaciones.
2. Presiona **Guardar evaluación**.
3. Sube el **informe psicolaboral final**. El proceso queda **Finalizado** y ya no se puede modificar.

![Evaluación finalizada](manual/14_evaluacion_finalizada.png)

---

## 7. Jefatura

La jefatura tiene una vista de **solo consulta**: ve indicadores y el avance de las solicitudes, pero **no puede modificar** candidatos, evaluaciones ni ofertas. Si intenta abrir otra pantalla interna, ve "Acceso restringido", y la API también lo bloquea (403).

Al iniciar sesión con `jefatura` llega al **Panel de jefatura**:

| Sección | Qué muestra |
| :--- | :--- |
| **Indicadores** | Postulaciones, pendientes, en proceso, entrevistas agendadas, finalizadas y casos atrasados |
| **Solicitudes por etapa** | Gráfico de barras con las etapas **Pendiente**, **En proceso** y **Finalizada** |
| **Carga de trabajo por responsable** | Gráfico con cuántas solicitudes tiene asignadas cada evaluador. "Sin asignar" son las que todavía no se derivan |
| **Seguimiento por responsable** | Por cada responsable: asignados, en proceso, finalizados y atrasados ("Al día" si no tiene atrasos) |
| **Casos atrasados** | Candidatos que llevan **más de 7 días en la misma etapa**, del más antiguo al más reciente. Un caso finalizado nunca aparece como atrasado |

![Panel de jefatura](manual/18_panel_jefatura.png)

**Filtros.** Arriba del panel puedes filtrar por **responsable**, **etapa** y rango de **fechas de solicitud**. Todos los números y gráficos se recalculan con los filtros. **Limpiar filtros** vuelve a mostrar todo.

![Filtros del panel de jefatura](manual/19_jefatura_filtros.png)

> El plazo para marcar un caso como atrasado es de 7 días por defecto y lo puede cambiar el equipo técnico (`JEFATURA_PLAZO_DIAS`).

---

## 8. Preguntas frecuentes

**¿Qué archivos acepta el CV?** PDF, DOC o DOCX de hasta 5 MB.

**¿Cómo se registran las anotaciones de entrevista?** El evaluador asignado marca la autorización del candidato y tiene dos opciones en la ficha: escribir en **Notas durante la entrevista** mientras entrevista (el borrador se conserva aunque recargue la página) o subir un archivo PDF, DOCX o TXT. Al presionar **Guardar anotaciones**, las notas quedan como archivo `.txt` en la carpeta privada del candidato.

**¿Por qué no puedo postular a una oferta?** Solo se puede postular a una oferta publicada. Las ofertas cerradas ya no reciben postulaciones.

**¿Puedo cambiar mi CV después de postular?** No desde el portal: por seguridad, cada postulación acepta un solo CV. Escribe al equipo de Reclutamiento.

**La página dice "No se pudo conectar con el servidor".** El backend está apagado o la dirección configurada en `VITE_API_URL` no es correcta (ver [Documento técnico](DOCUMENTO_TECNICO.md)).

**"Tu sesión expiró".** El token dura 60 minutos. Vuelve a iniciar sesión.

**"El apoyo de IA no está configurado".** Falta `GROQ_API_KEY` en el backend (ver [Documento técnico](DOCUMENTO_TECNICO.md#9-integración-de-inteligencia-artificial)).

**El bloque de Google Calendar dice "no está configurado".** Falta la variable `VITE_GOOGLE_CLIENT_ID` en el frontend (ver [Documento técnico](DOCUMENTO_TECNICO.md#8-integración-con-google-calendar)).

**Como jefatura, ¿puedo corregir el estado de un candidato?** No. La jefatura solo consulta. Los cambios los hace el analista (etapa técnica y derivación) o el evaluador (entrevista, informe y cierre).

**Me equivoqué en la hora de la entrevista.** Usa **Reprogramar entrevista** en la ficha del candidato. Google avisa a los invitados con la nueva hora.
