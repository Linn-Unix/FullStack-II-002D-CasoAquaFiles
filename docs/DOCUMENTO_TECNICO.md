# Documento técnico de integración · AquaFiles

Este documento describe cómo está construido AquaFiles: arquitectura, modelo de datos, API, seguridad, almacenamiento de CV, integraciones externas, variables de entorno y despliegue.

## Contenido

1. [Arquitectura](#1-arquitectura)
2. [Tecnologías](#2-tecnologías)
3. [Modelo de datos](#3-modelo-de-datos)
4. [API REST y Swagger](#4-api-rest-y-swagger)
5. [Autenticación JWT, sesión y permisos](#5-autenticación-jwt-sesión-y-permisos)
6. [Flujo de estados](#6-flujo-de-estados)
7. [Almacenamiento de CV e informes](#7-almacenamiento-de-cv-e-informes)
8. [Integración con Google Calendar](#8-integración-con-google-calendar)
9. [Integración de inteligencia artificial](#9-integración-de-inteligencia-artificial)
10. [Variables de entorno](#10-variables-de-entorno)
11. [Ejecución local y despliegue](#11-ejecución-local-y-despliegue)
12. [Decisiones de seguridad](#12-decisiones-de-seguridad)
13. [Mantenimiento, respaldo y evolución de identidad](#13-mantenimiento-respaldo-y-evolución-de-identidad)

---

## 1. Arquitectura

Monorepositorio con dos proyectos: el frontend en la raíz y el backend en `backend/`.

```mermaid
flowchart LR
    P[Postulante<br/>sin sesión] -->|HTTPS| F
    A[Analista / Evaluador / Jefatura<br/>con JWT] -->|HTTPS| F
    F[Frontend React + Vite<br/>Vercel] -->|fetch + Bearer JWT| B[Backend Spring Boot<br/>monolito /api/v1]
    B -->|JPA + Flyway| D[(MySQL)]
    B -->|archivos: disco o MySQL| S[/Carpeta privada del postulante<br/>ARCHIVOS_ALMACENAMIENTO/]
    F -->|OAuth del evaluador| G[Google Calendar API]
    F -->|guarda la reserva| B
    B -->|texto anonimizado + GROQ_API_KEY| X[IA en Groq]
    B -->|correo transaccional| R[Resend]
```

- **Frontend:** SPA en React. Llama a la API con `fetch` (`src/services/api.js`), que agrega el token, traduce los errores HTTP a mensajes en español y borra la sesión ante un 401.
- **Backend:** monolito en capas `controller → service → repository → entity`. Toda la lógica de negocio (transiciones de estado, reglas de ofertas, validación de archivos) está en los servicios.
- **Base de datos:** MySQL, versionada con migraciones Flyway (`V1` a `V13`; el número `V9` quedó reservado y no se usó).

## 2. Tecnologías

| Capa | Tecnologías |
| :--- | :--- |
| Frontend | React 19, React Router 7, Vite 8, Bootstrap 5, Bootstrap Icons |
| Backend | Java 21, Spring Boot 3.5, Spring Web, Spring Data JPA, Spring Security, Bean Validation |
| Seguridad | JWT (jjwt 0.12), BCrypt |
| Base de datos | MySQL 8 + Flyway. H2 en memoria solo para las pruebas |
| Documentación API | springdoc-openapi 2.8 (Swagger UI) |
| Pruebas | Vitest, React Testing Library, user-event, `@vitest/coverage-v8` · JUnit 5, Mockito, MockMvc, JaCoCo |
| Integraciones | Google Identity Services + Google Calendar API · IA en Groq · Resend para correo transaccional · Apache PDFBox para leer el CV |

## 3. Modelo de datos

```mermaid
erDiagram
    OFERTAS ||--o{ CANDIDATOS : "recibe postulaciones"
    CANDIDATOS ||--o{ ARCHIVOS : "tiene CV e informe"
    CANDIDATOS ||--o| EVALUACIONES : "tiene una evaluación"
    ARCHIVOS |o--o| EVALUACIONES : "es el informe de"
    USUARIOS ||..o{ CANDIDATOS : "responsable (por nombre)"
    CANDIDATOS ||--o| RESERVAS : "tiene una entrevista reservada"
    CANDIDATOS ||--o{ BITACORA : "registra su historial"

    OFERTAS {
        bigint id PK
        varchar cargo
        varchar familia "categoría"
        varchar ubicacion
        varchar modalidad "PRESENCIAL | HIBRIDA | REMOTA"
        int cupos
        varchar descripcion
        varchar funciones
        varchar requisitos
        varchar beneficios
        int sueldo_minimo
        int sueldo_maximo
        boolean publicada
        varchar estado "BORRADOR | PUBLICADA | DESPUBLICADA | CERRADA"
        date fecha_publicacion
        date fecha_cierre
        varchar motivo_cierre
    }
    CANDIDATOS {
        bigint id PK
        bigint oferta_id FK
        varchar nombre
        varchar rut UK
        varchar correo
        varchar telefono
        varchar cargo
        varchar familia
        varchar ubicacion
        varchar centro_costo
        varchar responsable
        varchar observaciones
        varchar estado
        date fecha_solicitud
        date fecha_derivacion
        date fecha_finalizacion
    }
    ARCHIVOS {
        bigint id PK
        bigint candidato_id FK
        varchar categoria "CV | INFORME | ANOTACIONES"
        varchar nombre_original
        varchar nombre_almacenado "carpeta/uuid.ext"
        varchar tipo_contenido
        bigint tamano
        datetime fecha_carga
        boolean autorizacion_registrada
    }
    EVALUACIONES {
        bigint id PK
        bigint candidato_id FK
        bigint informe_id FK
        date fecha_entrevista
        varchar resultado
        varchar observaciones
    }
    USUARIOS {
        bigint id PK
        varchar usuario UK
        varchar nombre
        varchar correo UK
        varchar clave "BCrypt"
        varchar rol "ANALISTA | EVALUADOR | JEFATURA"
        boolean activo
    }
    NOTIFICACIONES {
        bigint id PK
        varchar destinatario
        varchar evento
        varchar estado "ENVIADO | ERROR"
        varchar id_resend
        varchar detalle_error
        datetime fecha_creacion
    }
    RESERVAS {
        bigint id PK
        bigint candidato_id FK "único"
        varchar evento_id "id del evento de Google"
        datetime inicio
        int duracion_minutos
        varchar participantes "correos separados por coma"
        varchar url_meet
        varchar url_evento
        varchar estado "AGENDADA | REPROGRAMADA"
        varchar creada_por
        datetime fecha_creacion
        datetime fecha_modificacion
    }
    BITACORA {
        bigint id PK
        bigint candidato_id FK
        varchar accion
        varchar estado_anterior
        varchar estado_nuevo
        varchar usuario_responsable
        varchar comentario
        datetime fecha
    }
```

| Concepto del caso | Dónde está |
| :--- | :--- |
| Oferta laboral | Tabla `ofertas` |
| Postulante y postulación | Tabla `candidatos` (una postulación por RUT), ligada a `ofertas` por `oferta_id` |
| Solicitud de evaluación | Se crea en `evaluaciones` al derivar al candidato |
| Responsable | `candidatos.responsable`: nombre de un usuario con rol `EVALUADOR` |
| Estados | `candidatos.estado` (ver [sección 6](#6-flujo-de-estados)) |
| Entrevista agendada | Tabla `reservas`: evento de Google Calendar, enlace de Meet e invitados |
| Bitácora | Tabla `bitacora`: cada cambio de estado o derivación, con usuario y fecha |
| Jefatura | Rol `JEFATURA` en `usuarios`; consulta indicadores calculados desde `candidatos` |

**Migraciones Flyway** (`backend/src/main/resources/db/migration`):

| Versión | Cambio |
| :--- | :--- |
| V1 | Tabla `usuarios` |
| V2 | Tabla `candidatos` |
| V3 | Tabla `archivos` |
| V4 | Tabla `evaluaciones` |
| V5 | Columna `archivos.categoria` (CV o INFORME) |
| V6 | Tabla `ofertas` y `candidatos.oferta_id` |
| V7 | Tabla e índice de `notificaciones` |
| V8 | Correo único para usuarios internos |
| V10 | Tabla `reservas` (Google Calendar y Meet) |
| V11 | Tabla e índice de `bitacora` |
| V12 | Categoría de anotaciones con autorización y estado/cierre de ofertas |
| V13 | Tabla `contenido_archivos` (archivos guardados en MySQL con `ARCHIVOS_ALMACENAMIENTO=base-datos`) |

> Una migración ya aplicada **no se modifica**: Flyway valida su checksum. Coordina el siguiente número reservado antes de agregar una migración nueva.

## 4. API REST y Swagger

- Base: `/api/v1`.
- Documentación interactiva: **`http://localhost:8080/swagger-ui.html`** (JSON en `/v3/api-docs`). El botón **Authorize** acepta el token JWT.

![Swagger UI](manual/16_swagger.png)

| Método | Ruta | Acceso | Descripción |
| :--- | :--- | :--- | :--- |
| POST | `/auth/login` | Público | Inicia sesión y devuelve el JWT |
| POST | `/auth/renovar` | Con sesión | Entrega un token nuevo |
| GET | `/verificacion` | Público | Comprueba que la API está encendida |
| GET | `/portal/ofertas?busqueda=&familia=&modalidad=` | Público | Ofertas publicadas con filtros |
| GET | `/portal/ofertas/{id}` | Público | Detalle de una oferta publicada |
| POST | `/postulaciones` | Público | Registra la postulación (con `ofertaId`) |
| POST | `/postulaciones/{id}/cv` | Público, una vez | Sube el CV de la postulación |
| GET | `/candidatos/consulta?rut=` | Público | Estado general de la postulación por RUT |
| GET, POST | `/ofertas` | Analista | Listar y crear ofertas |
| GET, PUT, DELETE | `/ofertas/{id}` | Analista | Ver, editar y eliminar (si no tiene postulaciones) |
| PATCH | `/ofertas/{id}/publicar` · `/despublicar` | Analista | Publicar o quitar del portal |
| PATCH | `/ofertas/{id}/cerrar` | Analista | Cierra una oferta despublicada con un motivo |
| GET, POST | `/candidatos` | Analista | Listar con filtros y crear |
| GET, PUT | `/candidatos/{id}` | Analista | Ver y editar |
| PATCH | `/candidatos/{id}/aprobar` · `/rechazar` | Analista | Etapa técnica |
| PATCH | `/candidatos/{id}/derivar` | Analista | Deriva con `{"responsable": "..."}` |
| PATCH | `/candidatos/{id}/agendar` · `/finalizar` | Evaluador | Cambios de estado del evaluador |
| GET | `/candidatos/{id}/bitacora` | Analista | Historial de acciones del candidato |
| GET | `/candidatos/{id}/archivos` | Analista y evaluador | Lista el CV y el informe |
| POST | `/candidatos/{id}/archivos/anotaciones` | Evaluador asignado | Sube anotaciones PDF, DOCX o TXT y registra autorización. Las notas escritas en vivo en la ficha se envían como un `.txt` por este mismo endpoint |
| GET | `/archivos/{id}/descargar` | Analista y evaluador | Descarga el archivo; las anotaciones solo las descarga el analista o el evaluador asignado |
| DELETE | `/archivos/{id}` | Analista | Elimina un archivo |
| GET | `/evaluaciones` · `/evaluaciones/{id}` | Evaluador | Solicitudes de evaluación |
| PUT | `/evaluaciones/{id}` | Evaluador | Fecha, resultado y observaciones |
| POST | `/evaluaciones/{id}/informe` | Evaluador | Sube el informe y finaliza el proceso |
| GET | `/usuarios/evaluadores` | Analista | Responsables disponibles |
| GET | `/dashboard/resumen` | Analista y jefatura | Indicadores del proceso |
| GET | `/dashboard/jefatura?responsable=&etapa=&desde=&hasta=` | Analista y jefatura | Panel de jefatura: etapas, entrevistas agendadas, carga por responsable y casos atrasados |
| GET | `/reservas?candidatoId=` | Analista y evaluador | Reserva de entrevista del candidato (lista vacía si no tiene) |
| POST | `/reservas` | Evaluador | Guarda la entrevista creada en Google Calendar (evento, fecha, invitados y Meet) |
| PUT | `/reservas/{id}` | Evaluador | Reprograma la misma reserva: nueva fecha y, opcionalmente, nuevos invitados |
| GET | `/notificaciones` | Analista | Últimas 100 notificaciones, de la más reciente a la más antigua |
| POST | `/ia/candidatos/{id}/analisis` | Analista | Sugerencia de la IA: puntaje orientativo, requisitos, fortalezas, brechas, preguntas y criterios |

**Respuestas de error.** Todas tienen el mismo formato (`ManejadorErrores`):

```json
{ "fecha": "2026-11-25T23:37:29", "estado": 400, "mensaje": "Hay datos inválidos en el formulario.",
  "campos": { "modalidad": "La modalidad es obligatoria." } }
```

| Código | Cuándo |
| :---: | :--- |
| 400 | Validación (`@Valid`), JSON mal escrito, parámetro inválido, archivo con formato o tamaño no permitido |
| 401 | Sin token, token falso o vencido, o credenciales incorrectas |
| 403 | El rol no tiene permiso para esa ruta |
| 404 | El recurso no existe (o la oferta no está publicada, para el portal) |
| 503 | El apoyo de IA no está configurado, se alcanzó el límite del plan gratuito o la IA no respondió (el resto del sistema sigue funcionando) |
| 409 | Regla de negocio: RUT duplicado, cambio de estado no permitido, segundo CV, oferta cerrada, eliminar una oferta con postulaciones, agendar sin derivación o crear una segunda reserva |

**Correo con Resend.** `NotificacionService` envía avisos al postulante al recibir una postulación, al evaluador cuando se le asigna un caso y al postulante al agendar/reprogramar una entrevista o cerrar el proceso. Los cambios de estado hechos desde la ficha o el tablero Kanban también avisan al postulante: el **rechazo** (`POSTULACION_RECHAZADA`, con un mensaje respetuoso que agradece la postulación y no expone detalles de la evaluación), el **avance a entrevista** (`AVANCE_PROCESO`) y el **cierre** (`PROCESO_CERRADO`). Aprobar y derivar son etapas internas y no generan correo, porque el postulante sigue viendo «En revisión técnica». También avisa al analista cuando llega una postulación. Cada intento registra destinatario, evento, estado, identificador de Resend o detalle de error. Una falla HTTP, de conexión o de configuración se registra como `ERROR` y no interrumpe el flujo principal; las plantillas no adjuntan el CV. El dashboard del analista consulta solo los 100 registros más recientes.

**Destinatario de prueba.** Si `RESEND_DESTINATARIO_PRUEBAS` tiene un correo, *todos* los avisos se envían a esa casilla autorizada del equipo en lugar del destinatario real. El asunto queda como `[Prueba · para <destinatario original>] …` y el cuerpo lo repite, mientras que el registro conserva el destinatario original. Se usa en la demostración porque las cuentas `@aquachile.cl` de prueba son ficticias y pertenecen a un dominio real; además, el plan gratuito de Resend sin dominio verificado solo envía a la casilla de la propia cuenta.

## 5. Autenticación JWT, sesión y permisos

El inicio y la renovación de sesión requieren una cuenta activa con correo corporativo `@aquachile.cl`. Si la cuenta tiene un correo inválido, el login devuelve el mismo error genérico que unas credenciales incorrectas.

1. `POST /auth/login` compara la clave con el hash **BCrypt** guardado y responde con un **JWT** firmado con `JWT_SECRETO` (HMAC). El token incluye el usuario (`sub`), el rol y el nombre, y vence a los `JWT_EXPIRACION_MINUTOS` (60 por defecto).
2. El frontend guarda la sesión en `localStorage` (`src/services/sesion.js`) y envía `Authorization: Bearer <token>` en cada petición.
3. `JwtFiltro` valida la firma y la fecha de vencimiento en cada petición. Si el token no es válido, la petición sigue **sin usuario** y Spring Security responde 401.
4. `SecurityConfig` define los permisos por ruta y rol (tabla de la [sección 4](#4-api-rest-y-swagger)). El servidor es **sin estado** (`STATELESS`): no hay sesiones en memoria.
5. **Cerrar sesión** borra el token del navegador. Si la API responde 401 (token vencido), el frontend también borra la sesión y pide iniciar sesión otra vez.

**Doble protección.** En el frontend, `RutaProtegida` oculta las pantallas que no corresponden al rol. En el backend, cada ruta interna exige el rol correcto. Ocultar un botón no reemplaza la autorización: sin el rol adecuado, la API responde 403 aunque se llame directamente.

Hay tres roles internos:

| Rol | Permisos en la API |
| :--- | :--- |
| **ANALISTA** | Ofertas, candidatos, derivación, IA, notificaciones, dashboard y consulta de reservas |
| **EVALUADOR** | Evaluaciones, agendar y finalizar, anotaciones, informe y crear o reprogramar reservas |
| **JEFATURA** | Solo `GET /dashboard/**`. Cualquier otra ruta interna responde **403**, así que no puede modificar información |

El postulante no tiene cuenta: usa las rutas públicas.

**Acceso corporativo simulado.** El selector de cuentas de prueba de `LoginPage` solo completa el nombre de usuario. La persona todavía debe escribir su contraseña y el backend autentica con el endpoint normal y emite el JWT. No existe conexión con Microsoft Entra ID ni se debe presentar esta demostración como inicio de sesión único real.

## 6. Flujo de estados

```mermaid
stateDiagram-v2
    [*] --> REVISION: postulación / nueva solicitud
    REVISION --> APROBADO: aprobar (analista)
    REVISION --> RECHAZADO: rechazar (analista)
    APROBADO --> DERIVADO: derivar con responsable (analista)
    DERIVADO --> AGENDADO: fecha de entrevista (evaluador)
    AGENDADO --> FINALIZADO: resultado + informe (evaluador)
    RECHAZADO --> [*]
    FINALIZADO --> [*]
```

Las ofertas tienen un ciclo separado: `BORRADOR → PUBLICADA ↔ DESPUBLICADA → CERRADA`. Para cerrar una oferta primero debe estar despublicada y se registra el motivo y la fecha efectiva del cierre. Una oferta cerrada no vuelve a publicarse ni acepta nuevas postulaciones.

`CandidatoService.transicionPermitida` rechaza con 409 cualquier salto que no esté en el diagrama. Para el dashboard, los estados se agrupan en los tres de referencia del caso:

| Etapa | Estados |
| :--- | :--- |
| **Pendiente** | REVISION |
| **En proceso** | APROBADO, DERIVADO, AGENDADO |
| **Finalizada** | FINALIZADO, RECHAZADO |

El postulante ve una versión simplificada (`EstadoCandidato.etiquetaParaPostulante`) que no revela decisiones internas.

### Panel de jefatura

`PanelJefaturaService` calcula los indicadores con los datos de `candidatos` (solo lectura, `@Transactional(readOnly = true)`):

- **Etapas:** pendientes, en proceso y finalizadas, con la misma agrupación de la tabla anterior. **Entrevistas agendadas** cuenta los candidatos en estado `AGENDADO`.
- **Carga por responsable:** agrupa por `candidatos.responsable` (los no derivados quedan como "Sin asignar") y cuenta asignados, en proceso, finalizados y atrasados.
- **Casos atrasados:** un caso no finalizado está atrasado si lleva **más días que `JEFATURA_PLAZO_DIAS`** (7 por defecto) en la etapa actual. Los días se cuentan desde `fecha_derivacion` si ya fue derivado y, si no, desde `fecha_solicitud`.
- **Filtros opcionales:** `responsable`, `etapa` (Pendiente, En proceso o Finalizada) y rango `desde`–`hasta` sobre la fecha de solicitud. Un rango invertido o una etapa inexistente responden 400. La lista de responsables del filtro siempre se arma con todos los casos.

## 7. Almacenamiento de CV e informes

Al confirmar la postulación, el frontend registra la postulación y luego sube el CV. El backend (`ArchivoService`):

1. **Valida** que el archivo exista, pese como máximo 5 MB y sea `.pdf`, `.doc` o `.docx`.
2. **Crea automáticamente la carpeta del postulante** dentro de `ARCHIVOS_DIRECTORIO`, con su nombre sin tildes ni espacios y su identificador único: por ejemplo, `uploads/maria-jose-nunez-1/`.
3. Guarda el archivo con un nombre aleatorio (UUID) para que no se repita ni revele datos: `uploads/maria-jose-nunez-1/14114f39-….pdf`.
4. Registra el archivo en la tabla `archivos`, ligado al candidato y, por medio de él, a la oferta.
5. El informe psicolaboral se guarda en la misma carpeta, con categoría `INFORME`.
6. El evaluador asignado puede guardar una transcripción como `ANOTACIONES` (PDF, DOCX o TXT) después de registrar la autorización del candidato. La autorización queda asociada al archivo; su descarga se limita al analista y al evaluador asignado.

**Privacidad y acceso:**

- La carpeta está fuera del frontend y no se publica como recurso estático. Solo se accede por `GET /archivos/{id}/descargar`, que exige rol analista o evaluador.
- La subida pública del CV se permite **una sola vez** por postulación, para que nadie reemplace el CV de otra persona.
- Las rutas guardadas se validan para que no salgan del directorio base (protección contra `../`).
- `uploads/` está en `.gitignore`.

**Persistencia.** Dónde se guardan los bytes lo decide `ARCHIVOS_ALMACENAMIENTO` (paquete `almacenamiento`, interfaz `AlmacenamientoArchivos`). En los dos modos se mantiene la misma carpeta lógica `nombre-del-postulante-ID/uuid.ext`, registrada en `archivos.nombre_almacenado`:

| Modo | Dónde quedan los archivos | Cuándo usarlo |
| :--- | :--- | :--- |
| `disco` (por defecto) | Carpetas reales en `ARCHIVOS_DIRECTORIO` (`AlmacenamientoDisco`) | Desarrollo local y presentación en local: la carpeta del postulante se ve en el explorador |
| `base-datos` | Tabla `contenido_archivos` de MySQL (`AlmacenamientoBaseDatos`, migración `V13`), con la ruta de la carpeta como clave | **Despliegue** en un servidor sin disco persistente, como Render gratis. `render.yaml` ya lo activa |

Con `base-datos`, un reinicio o un nuevo despliegue de Render **no borra los CV**: quedan en MySQL administrado (Aiven), que es persistente y tiene respaldos. Además, el archivo y su registro se guardan en la **misma transacción**: o quedan los dos o ninguno. Los archivos pesan 5 MB como máximo, así que caben sin problema en la base.

Para un uso corporativo con muchos archivos, el siguiente paso sería un almacenamiento de objetos privado (por ejemplo, S3 o Azure Blob Storage, acorde con Microsoft Entra ID): basta con agregar otra implementación de `AlmacenamientoArchivos`, sin cambiar el resto del sistema.

## 8. Integración con Google Calendar

Basada en el ejemplo `aqua-calendar` entregado por el profesor (`src/services/googleCalendar.js` y `src/components/AgendarGoogleCalendar.jsx`):

1. Con la entrevista agendada, el evaluador elige la hora y presiona **Crear evento con Google Meet**.
2. **Google Identity Services** (`index.html` carga `https://accounts.google.com/gsi/client`) abre la ventana de permiso de Google y entrega un token de acceso con el permiso `calendar.events`.
3. El frontend crea el evento en el calendario del evaluador (`POST https://www.googleapis.com/calendar/v3/calendars/primary/events?conferenceDataVersion=1&sendUpdates=all`): 30 minutos, enlace de Google Meet e invitación al correo del candidato.
4. Se muestran los enlaces **Ver en Google Calendar** y **Entrar a Google Meet**.
5. El frontend **guarda la reserva** en AquaFiles (`POST /reservas`): id del evento, fecha y hora, duración, invitados, enlaces y estado `AGENDADA`. `ReservaService` deja la evaluación con la misma fecha y el candidato en `AGENDADO`.
6. **Reprogramar:** el frontend mueve el **mismo evento** con `PATCH …/events/{eventoId}?sendUpdates=all` (Google avisa a los invitados) y luego actualiza la reserva (`PUT /reservas/{id}`, estado `REPROGRAMADA`). El backend sincroniza la fecha de la evaluación y envía el correo de entrevista reprogramada.

El evaluador elige la hora y los participantes (correos validados en el frontend y en el backend). Cada candidato tiene **una sola reserva vigente**: una segunda reserva responde 409, y el cambio se hace reprogramando. Si Google crea el evento pero AquaFiles no puede guardarlo, la interfaz lo avisa para que el evaluador lo revise antes de reintentar.

**Configuración:**

1. En Google Cloud Console, crea un **ID de cliente de OAuth** de tipo "Aplicación web".
2. En **Orígenes de JavaScript autorizados**, agrega `http://localhost:5173` y la URL de Vercel.
3. Activa la **Google Calendar API** en el proyecto.
4. Define `VITE_GOOGLE_CLIENT_ID` en `.env.local` (local) y en Vercel.

El token de Google **no** pasa por el backend ni se guarda: Google lo entrega directamente al navegador del evaluador. Sin `VITE_GOOGLE_CLIENT_ID`, el bloque muestra "Google Calendar no está configurado" y el resto del sistema funciona igual.

## 9. Integración de inteligencia artificial

AquaFiles usa un modelo de lenguaje en **Groq** (`qwen/qwen3.8-27b`, configurable con `GROQ_MODELO`) como **apoyo al analista** en la ficha del candidato. La integración sigue el ejemplo **`aqua-ia`** entregado por el profesor (mismo proveedor, modelo, parámetros y forma de las instrucciones), adaptado al backend en Spring Boot y con anonimización del CV. Se eligió la opción de la pauta "puntuación orientativa de adecuación del CV al cargo", complementada con preguntas sugeridas para la entrevista.

![Apoyo de IA en la ficha del analista](manual/17_apoyo_ia.png)

**Cómo funciona** (`IaService`, `ClienteGroq`, `Anonimizador`):

```mermaid
sequenceDiagram
    participant A as Analista (React)
    participant B as Backend
    participant G as IA en Groq
    A->>B: POST /api/v1/ia/candidatos/{id}/analisis (JWT de analista)
    B->>B: Lee el texto del CV en PDF (PDFBox)
    B->>B: Quita nombre, RUT, correo y teléfono, y recorta a 6.000 caracteres
    B->>G: Reglas + cargo, funciones, requisitos y CV anonimizado
    G-->>B: JSON con puntaje, resumen, requisitos (cumple/parcial/no), fortalezas, brechas, preguntas y criterios
    B-->>A: Sugerencia + advertencia (no cambia el estado del candidato)
```

1. El analista presiona **Analizar CV con IA**.
2. El backend toma el cargo, las funciones y los requisitos de la **oferta**, las observaciones técnicas y el **texto del CV** (solo PDF).
3. `Anonimizador` reemplaza el nombre (con o sin tildes), el RUT, los correos y los teléfonos por `[nombre]`, `[rut]`, `[correo]` y `[teléfono]`.
4. Se envía a Groq (`reasoning_format: hidden`, `temperature: 0.2`, `max_completion_tokens: 950`, como el ejemplo del profesor) con instrucciones fijas (`IaService.INSTRUCCIONES`): evaluar solo experiencia, formación y habilidades relacionadas con el cargo, ignorar edad, género, origen, salud y otros datos personales, y declarar la información faltante en vez de inventarla.
5. La respuesta se valida: debe ser JSON y el puntaje se limita a 0–100. Si la IA falla o responde en otro formato, la API devuelve **503** con un mensaje claro. Si se alcanza el límite del plan gratuito (429), el mensaje pide esperar un minuto o usar un CV más corto.

**Revisión humana y límites (punto 9.a de la pauta):**

| Requisito | Cómo se cumple |
| :--- | :--- |
| Apoyo, no decisión | El endpoint **no modifica** al candidato. Aprobar, rechazar y derivar siguen siendo botones manuales del analista |
| Criterios visibles | La sugerencia muestra cada **requisito** del cargo como cumple, parcial o no, y los **criterios** con que se llegó al puntaje |
| Advertir limitaciones | Cada respuesta incluye la advertencia "Sugerencia generada por IA… puede equivocarse" y el texto **"Revisión humana obligatoria"** |
| Sin datos sensibles a terceros | Solo sale el texto anonimizado: nunca el nombre, el RUT, el correo, el teléfono ni el archivo del CV. En la demo se usan CV ficticios |
| Clave segura | `GROQ_API_KEY` vive solo en el backend (variable de entorno). El frontend nunca ve la clave |
| Sesgos | Las instrucciones prohíben usar datos personales para evaluar |

**Limitaciones conocidas.** Solo se lee el texto de CV en PDF (un Word se evalúa sin CV, y la pantalla lo avisa). El puntaje depende del modelo y puede variar entre ejecuciones. No se guarda la sugerencia: es una ayuda puntual para el analista.

**Configuración:** crear una clave gratuita en https://console.groq.com (**API Keys**) y definir `GROQ_API_KEY` en `backend/.env` (local) o en Render. Sin la clave, el botón responde "El apoyo de IA no está configurado" y el resto del sistema funciona igual.

## 10. Variables de entorno

**Backend** (`backend/.env`, ver `backend/.env.example`):

| Variable | Uso | Valor por defecto |
| :--- | :--- | :--- |
| `DB_URL` | URL JDBC de MySQL | `jdbc:mysql://localhost:3306/aquafiles?...` |
| `DB_USUARIO` / `DB_CLAVE` | Credenciales de la base | `aquafiles` / (obligatoria) |
| `JWT_SECRETO` | Clave para firmar los JWT (mínimo 32 caracteres) | Solo para desarrollo |
| `JWT_EXPIRACION_MINUTOS` | Duración del token | `60` |
| `CORS_ORIGENES` | Orígenes del frontend, separados por coma | `http://localhost:5173` |
| `ARCHIVOS_DIRECTORIO` | Carpeta privada de CV e informes (modo `disco`) | `uploads` |
| `ARCHIVOS_ALMACENAMIENTO` | `disco` (carpetas en el servidor) o `base-datos` (MySQL, para Render) | `disco` |
| `CREAR_USUARIOS_PRUEBA` | Crea los usuarios y ofertas ficticias al arrancar | `true` |
| `CLAVE_USUARIOS_PRUEBA` | Clave de los usuarios ficticios | `aqua123` |
| `GROQ_API_KEY` | Clave de Groq (empieza con `gsk_`). Sin ella, la IA responde 503 | (vacía) |
| `GROQ_MODELO` | Modelo de Groq | `qwen/qwen3.8-27b` |
| `GROQ_URL` | Dirección de la API | `https://api.groq.com/openai/v1/chat/completions` |
| `RESEND_API_URL` | Endpoint de Resend | `https://api.resend.com/emails` |
| `RESEND_API_KEY` | Clave secreta de Resend (solo backend) | (vacía) |
| `RESEND_FROM_EMAIL` | Remitente verificado en Resend | (vacío) |
| `RESEND_DESTINATARIO_PRUEBAS` | Casilla de prueba autorizada: si tiene valor, todos los correos se envían ahí | (vacío) |
| `JEFATURA_PLAZO_DIAS` | Días en una misma etapa antes de marcar un caso como atrasado | `7` |
| `PORT` | Puerto HTTP | `8080` |

**Frontend** (`.env.local`, ver `.env.example`):

| Variable | Uso |
| :--- | :--- |
| `VITE_API_URL` | URL de la API, por ejemplo `http://localhost:8080/api/v1` |
| `VITE_GOOGLE_CLIENT_ID` | ID de cliente OAuth de Google para Calendar |

Los archivos `.env`, `.env.local` y `backend/.env` están en `.gitignore`. Solo se suben los `.env.example`, sin valores reales.

## 11. Ejecución local y despliegue

**Local:**

```bash
# 1. Base de datos: crear "aquafiles" en MySQL (ver backend/README.md)
# 2. Backend
cd backend
cp .env.example .env      # completar DB_CLAVE y JWT_SECRETO
mvn spring-boot:run       # http://localhost:8080  ·  Swagger: /swagger-ui.html
# 3. Frontend (otra terminal, en la raíz)
cp .env.example .env.local
npm install
npm run dev               # http://localhost:5173
```

**Despliegue:** ver [`GUIA_DESPLIEGUE.md`](GUIA_DESPLIEGUE.md). En resumen:
- Frontend en **Vercel** (`vercel.json` ya redirige las rutas de la SPA), con `VITE_API_URL` y `VITE_GOOGLE_CLIENT_ID`.
- Backend en **Render** con Docker (`backend/Dockerfile` y `render.yaml`), con las variables de la sección 10.
- MySQL administrado en **Aiven** (plan gratuito, conexión con SSL).
- Render gratis no tiene disco persistente, por eso `render.yaml` usa `ARCHIVOS_ALMACENAMIENTO=base-datos`: los CV, informes y anotaciones quedan en MySQL (Aiven) y sobreviven a reinicios y redespliegues.

Si no se dispone de backend público, la demostración se hace en local y se justifica en la presentación (límites de los planes gratuitos).

## 12. Decisiones de seguridad

| Decisión | Motivo |
| :--- | :--- |
| Claves con **BCrypt** | Nunca se guarda la contraseña original |
| **JWT sin estado** con vencimiento | Escala sin sesiones en el servidor; un token robado deja de servir al vencer |
| Permisos por rol **en el backend** | El frontend solo oculta; la API es la que autoriza |
| CSRF deshabilitado | La API no usa cookies; el token va en la cabecera `Authorization` |
| CORS limitado a `CORS_ORIGENES` | Solo el frontend propio puede llamar a la API desde el navegador |
| Validación de **tipo y tamaño** de archivo en el backend | No se confía en la validación del navegador |
| Un solo CV por postulación pública | Evita que se reemplace el CV de otra persona |
| Autorización registrada para anotaciones y permisos del evaluador asignado | Protege la información de entrevistas y deja constancia del consentimiento |
| CV en carpeta privada con nombre UUID | Los archivos no son públicos ni adivinables |
| El postulante ve solo **estados generales** | No se exponen decisiones ni observaciones internas |
| Secretos solo en variables de entorno | El repositorio no contiene claves ni `.env` |
| Usuarios de prueba desactivables (`CREAR_USUARIOS_PRUEBA=false`) | En producción no existen cuentas con clave conocida |
| Solo datos ficticios | Lo exige la pauta; no se publica información de personas reales |
| CV anonimizado antes de enviarlo a Groq | Ningún dato personal sale hacia el proveedor de IA |

**Riesgo conocido.** El token se guarda en `localStorage`, que es accesible por JavaScript. Una vulnerabilidad XSS podría leerlo. React escapa el contenido por defecto y la app no usa `dangerouslySetInnerHTML`; para producción se recomienda una cookie `HttpOnly` con protección CSRF.

## 13. Mantenimiento, respaldo y evolución de identidad

**Dependencias y parches.** Revisar periódicamente las versiones y avisos de seguridad de las dependencias npm y Maven; priorizar versiones corregidas, revisar cambios incompatibles y ejecutar lint, pruebas y build antes del despliegue. Mantener el lockfile (`package-lock.json`) sincronizado y no actualizar librerías directamente en producción sin validar la aplicación.

**Respaldo y recuperación.** Con `ARCHIVOS_ALMACENAMIENTO=base-datos`, un respaldo de MySQL incluye los registros y el contenido de los archivos juntos. Con `disco`, la base MySQL y el directorio configurado por `ARCHIVOS_DIRECTORIO` son persistencias distintas: respaldar ambos, proteger los respaldos con control de acceso y cifrado, y probar restauraciones. Coordinar la recuperación de la base con sus archivos para no dejar registros de CV/informes sin su contenido correspondiente. Definir frecuencia y retención según las necesidades operacionales; actualmente la aplicación no programa ni administra estos respaldos.

**Secretos.** No guardar `.env`, claves de Resend, credenciales MySQL ni `JWT_SECRETO` en Git o variables `VITE_*`. En despliegue, usar el almacén de secretos del proveedor, limitar quién puede leerlos y rotarlos si se sospecha exposición. Desactivar los usuarios ficticios con `CREAR_USUARIOS_PRUEBA=false` fuera de ambientes de demostración.

**Ruta futura a Microsoft Entra ID.** La interfaz actual es solo una simulación sobre las credenciales locales y JWT de AquaFiles. Una integración real requiere registrar la aplicación en el tenant, implementar OpenID Connect/OAuth 2.0 (Authorization Code con PKCE), validar issuer, audience, firma y expiración del token de Entra en el backend, y mapear la identidad estable y sus roles a usuarios autorizados. También requiere definir la estrategia de sesión y cierre de sesión; no basta con cambiar el botón o confiar en datos enviados por el navegador. Hasta que esa integración sea implementada y probada, deben mantenerse el login actual y la autorización por rol del backend.
