# Especificación de Requisitos de Software (ERS) · AquaFiles

**Proyecto:** AquaFiles · MVP de reclutamiento y evaluación psicolaboral para AquaChile
**Asignatura:** DSY1104 Desarrollo Fullstack II · Evaluación Final Transversal
**Equipo:** Felipe Barra, Aolani Caiguan y Renata Orellana
**Versión:** 1.0 (EFT)

> Todas las personas, RUT, correos y documentos usados en el sistema y en este documento son **ficticios**.

## Contenido

1. [Introducción](#1-introducción)
2. [Descripción general](#2-descripción-general)
3. [Requisitos funcionales](#3-requisitos-funcionales)
4. [Requisitos no funcionales](#4-requisitos-no-funcionales)
5. [Reglas de negocio](#5-reglas-de-negocio)
6. [Integraciones externas](#6-integraciones-externas)
7. [Trazabilidad con la pauta de la EFT](#7-trazabilidad-con-la-pauta-de-la-eft)
8. [Fuera de alcance y limitaciones conocidas](#8-fuera-de-alcance-y-limitaciones-conocidas)

---

## 1. Introducción

### 1.1 Propósito

Este documento describe **qué debe hacer** AquaFiles y **con qué condiciones de calidad**. Sirve como referencia común para el equipo, el docente y la contraparte de AquaChile, y para verificar que cada requisito tiene una implementación y una evidencia.

### 1.2 Problema

Hoy el proceso de selección y evaluación psicolaboral de AquaChile está repartido entre **Excel, Planner y correo electrónico**. Las ofertas, los CV, las solicitudes de evaluación y los informes quedan en lugares distintos. No hay un responsable visible por caso ni una forma simple de medir plazos y carga de trabajo.

### 1.3 Alcance

AquaFiles centraliza el proceso en una sola aplicación web:

1. **Publicación** de ofertas laborales en un portal público.
2. **Postulación** con CV y creación automática de una **carpeta privada** por postulante.
3. **Revisión técnica** por el analista, con apoyo de **IA** y revisión humana obligatoria.
4. **Derivación** a un evaluador responsable y **agenda** de la entrevista en Google Calendar con Meet.
5. **Evaluación psicolaboral**, informe final y cierre.
6. **Seguimiento**: Kanban, bitácora, notificaciones por correo y **panel de jefatura**.

El portal de ofertas es una etapa del proceso, **no** el objetivo principal: no es una tienda ni un sistema de nómina.

### 1.4 Definiciones

| Término | Significado |
| :--- | :--- |
| **Postulación / candidato** | Registro de una persona que postula a una oferta o que el analista ingresa directamente |
| **Solicitud de evaluación** | Derivación de un candidato a un evaluador para la evaluación psicolaboral |
| **Etapa** | Agrupación de estados para seguimiento: **Pendiente**, **En proceso** y **Finalizada** |
| **Carpeta del postulante** | Directorio privado `nombre-del-postulante-ID` con el CV, el informe y las anotaciones |
| **Reserva** | Entrevista guardada en AquaFiles con su evento de Google Calendar y enlace de Meet |
| **Bitácora** | Historial de acciones sobre un candidato: quién hizo qué y cuándo |
| **JWT** | Token firmado que identifica al usuario interno y su rol en cada petición |

### 1.5 Referencias

- Pauta de la Evaluación Final Transversal DSY1104 · AquaChile 2026.
- Evaluación Parcial 3 y Anexo de Requerimiento MVP del caso AquaChile.
- Retroalimentación de AquaChile en las presentaciones de EA3 (25 de noviembre de 2026).
- [Documento técnico](DOCUMENTO_TECNICO.md), [Manual de usuario](MANUAL_USUARIO.md) e [Informe de pruebas](INFORME_PRUEBAS.md).

---

## 2. Descripción general

### 2.1 Perspectiva del producto

Aplicación web de tres capas: frontend en **React**, backend **monolítico en Spring Boot** con API REST documentada en Swagger, y base de datos **MySQL** versionada con Flyway. Se integra con **Resend** (correos), **Google Calendar y Meet** (entrevistas) y **Groq** (IA). El detalle está en el [Documento técnico](DOCUMENTO_TECNICO.md).

### 2.2 Usuarios y roles

| Rol | Necesita cuenta | Qué hace | Qué **no** puede hacer |
| :--- | :---: | :--- | :--- |
| **Postulante** | No | Busca ofertas, postula con su CV y consulta su estado con el RUT | Ver datos internos, observaciones o criterios de evaluación |
| **Analista de Reclutamiento** | Sí | Administra ofertas, revisa postulaciones, usa la IA, aprueba, rechaza y deriva con responsable, y ve el dashboard | Agendar ni registrar la evaluación psicolaboral |
| **Profesional Evaluador** | Sí | Ve los casos derivados, agenda y reprograma la entrevista, sube anotaciones e informe, y cierra el proceso | Cambiar la decisión técnica, administrar ofertas o ver el panel de jefatura |
| **Jefatura** | Sí | Consulta indicadores, carga de trabajo por responsable y casos atrasados | Modificar candidatos, evaluaciones u ofertas (solo lectura) |

Las cuentas internas usan correos corporativos `@aquachile.cl` **ficticios**.

### 2.3 Restricciones

- Frontend en React con Bootstrap 5. Backend monolítico. Base de datos persistente.
- API REST documentada con OpenAPI/Swagger y protegida con JWT.
- Cobertura de pruebas de al menos **85 % de líneas** en el frontend y en el backend, por separado.
- Solo datos ficticios. Ninguna credencial real en el repositorio.
- Las integraciones externas se prueban con **cuentas de demostración** autorizadas.

### 2.4 Supuestos y dependencias

- Para Resend se requiere una clave y un remitente verificados. Sin ellos, los envíos quedan registrados con estado `ERROR` y el proceso continúa.
- Para Google Calendar se requiere un ID de cliente OAuth y que la cuenta usada esté autorizada como usuario de prueba.
- Para la IA se requiere una clave de Groq. Sin ella, la función responde "no configurada" y el resto del sistema funciona igual.
- El acceso con **Microsoft Entra ID** no se integra de verdad: se **simula** el flujo y se documenta la migración (ver [Documento técnico, sección 13](DOCUMENTO_TECNICO.md#13-mantenimiento-respaldo-y-evolución-de-identidad)).

---

## 3. Requisitos funcionales

Prioridad: **Alta** (indispensable para el flujo del caso), **Media** (mejora relevante para la gestión) o **Baja**.
Estado: ✅ implementado y con pruebas · ⚠️ implementado parcialmente.

### 3.1 Portal público y ofertas

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-01 | Crear y editar ofertas con cargo, familia, ubicación, modalidad, cupos, descripción, funciones, requisitos, beneficios y rango de sueldo | Analista | Alta | La oferta se guarda en **Borrador**; los campos inválidos muestran su mensaje y la API responde 400 | ✅ |
| RF-02 | Publicar, despublicar y cerrar ofertas, indicando el motivo de cierre (falta de cupos o decisión administrativa) | Analista | Alta | Solo las publicadas aparecen en el portal; una oferta cerrada no acepta postulaciones (409) | ✅ |
| RF-03 | Eliminar una oferta solo si no tiene postulaciones | Analista | Media | Con postulaciones, la API responde 409 | ✅ |
| RF-04 | Buscar y filtrar ofertas por texto, categoría y modalidad sin iniciar sesión | Público | Alta | El portal responde sin token y muestra solo ofertas publicadas | ✅ |
| RF-05 | Ver el detalle completo de una oferta: funciones, requisitos, beneficios, sueldo, cupos y fechas | Público | Alta | El detalle de una oferta no publicada responde 404 | ✅ |

### 3.2 Postulación y carpeta privada

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-06 | Postular con nombre, RUT, correo, teléfono, centro de costos y CV | Postulante | Alta | Se valida el RUT con dígito verificador, el correo y el teléfono, en el frontend y en el backend | ✅ |
| RF-07 | Crear automáticamente la carpeta privada `nombre-ID` al recibir el CV | Sistema | Alta | El CV queda en la carpeta con nombre UUID y registrado en la base, ligado a la postulación y la oferta | ✅ |
| RF-08 | Validar formato (PDF, DOC o DOCX) y tamaño (máximo 5 MB) del CV | Sistema | Alta | Un formato o tamaño no permitido responde 400 | ✅ |
| RF-09 | Aceptar un solo CV por postulación desde el portal público | Sistema | Alta | Un segundo CV responde 409 | ✅ |
| RF-10 | Descargar archivos de la carpeta solo con sesión de analista o evaluador | Analista, evaluador | Alta | Sin token 401; la jefatura y el público no acceden | ✅ |
| RF-11 | Consultar el estado general de la postulación con el RUT | Postulante | Media | Muestra el estado simplificado y la fecha de entrevista, sin datos internos | ✅ |
| RF-12a | Conservar los archivos de la carpeta aunque el servidor se reinicie o se vuelva a desplegar | Sistema | Alta | Con `ARCHIVOS_ALMACENAMIENTO=base-datos` (activo en Render) el archivo se guarda en MySQL y se descarga igual después de un reinicio | ✅ |
| RF-12 | Guardar anotaciones o transcripción de la entrevista (PDF, DOCX o TXT) en la misma carpeta, con autorización del candidato | Evaluador asignado | Media | Sin autorización marcada la API responde 400; la autorización queda registrada | ✅ |

### 3.3 Gestión interna y evaluación

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-13 | Registrar candidatos directamente (nueva solicitud) y editarlos | Analista | Media | RUT duplicado responde 409 | ✅ |
| RF-14 | Guardar observaciones técnicas, aprobar o rechazar la etapa técnica | Analista | Alta | Las observaciones las lee el evaluador; no se puede saltar etapas (409) | ✅ |
| RF-15 | Derivar al evaluador eligiendo un **responsable** obligatorio | Analista | Alta | Sin responsable el botón está deshabilitado y la API responde 400 | ✅ |
| RF-16 | Ver el avance en un **tablero Kanban** Pendiente → En proceso → Finalizada | Analista | Alta | Mover una tarjeta respeta las reglas de transición y queda guardado | ✅ |
| RF-17 | Registrar en una **bitácora** cada cambio de estado y derivación, con usuario y fecha | Sistema | Alta | La pestaña Bitácora muestra el historial del candidato | ✅ |
| RF-18 | Registrar la evaluación: resultado (Recomendable, Recomendable con observaciones, No recomendable) y observaciones | Evaluador | Alta | Un resultado fuera de la lista responde 400 | ✅ |
| RF-19 | Subir el informe psicolaboral y cerrar el proceso | Evaluador | Alta | Sin resultado guardado no se puede subir (409); el proceso queda **Finalizado** y no se modifica | ✅ |

### 3.4 Agenda con Google Calendar y Meet

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-20 | Elegir fecha, hora y participantes de la entrevista | Evaluador | Alta | Los correos de los participantes se validan antes de llamar a Google | ✅ |
| RF-21 | Crear el evento en Google Calendar con enlace de Meet e invitaciones | Evaluador | Alta | Google crea el evento y envía las invitaciones (`sendUpdates=all`) | ✅ |
| RF-22 | Guardar la reserva: id del evento, fecha y hora, invitados, enlace de Meet y estado | Sistema | Alta | Queda en la tabla `reservas`; el candidato pasa a **Agendado** y la evaluación toma la misma fecha | ✅ |
| RF-23 | Consultar y **reprogramar** la reserva manteniendo el mismo evento | Evaluador (consulta también el analista) | Alta | Se mueve el evento en Google, la reserva queda **Reprogramada** y la fecha se sincroniza; una segunda reserva responde 409 | ✅ |

### 3.5 Notificaciones (Resend)

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-24 | Enviar correos en los eventos del proceso: postulación recibida, nueva postulación al analista, asignación al evaluador, entrevista agendada o reprogramada y cierre | Sistema | Alta | Cada intento queda registrado con destinatario, evento y estado | ✅ |
| RF-25 | Comunicar con respeto el **rechazo** de la postulación | Sistema | Media | Al rechazar se envía un correo al postulante | ⚠️ Pendiente: hoy el rechazo no genera correo |
| RF-26 | Ver el registro de notificaciones, con su resultado y error | Analista | Media | El dashboard muestra los últimos 100 envíos | ✅ |

### 3.6 Indicadores y jefatura

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-27 | Dashboard del analista por estado, familia, ubicación y tiempos promedio | Analista | Media | Los datos vienen del backend | ✅ |
| RF-28 | Panel de jefatura con postulaciones, pendientes, en proceso, entrevistas agendadas, finalizadas y casos atrasados | Jefatura | Alta | Los indicadores se calculan con datos persistentes | ✅ |
| RF-29 | Carga de trabajo y seguimiento por responsable, con gráficos | Jefatura | Alta | Muestra asignados, en proceso, finalizados y atrasados por responsable | ✅ |
| RF-30 | Detectar casos atrasados: más días que el plazo (7 por defecto) en la misma etapa | Sistema | Alta | Los casos finalizados no cuentan como atrasados; el plazo se configura con `JEFATURA_PLAZO_DIAS` | ✅ |
| RF-31 | Filtrar el panel por responsable, etapa y rango de fechas | Jefatura | Media | Un rango con "desde" posterior a "hasta" responde 400 | ✅ |
| RF-32 | La jefatura no puede modificar información | Sistema | Alta | Cualquier operación distinta de consultar indicadores responde 403 | ✅ |

### 3.7 Acceso, seguridad y ayuda

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-33 | Iniciar y cerrar sesión con usuario y contraseña; el backend entrega un JWT | Personal interno | Alta | Credenciales malas responden 401; al cerrar sesión se borran el token y los datos cargados | ✅ |
| RF-34 | Exigir correo corporativo `@aquachile.cl` en las cuentas internas | Sistema | Media | Una cuenta sin ese dominio no puede iniciar sesión | ✅ |
| RF-35 | Simular el acceso corporativo con Microsoft Entra ID | Personal interno | Media | La pantalla lo indica como **simulado**; no se conecta a Microsoft | ✅ |
| RF-36 | Mostrar a cada rol solo sus pantallas y proteger las rutas en la API | Sistema | Alta | Sin sesión o con otro rol: "Acceso restringido" en la interfaz y 401/403 en la API | ✅ |
| RF-37 | Tutorial guiado por rol la primera vez, con opción de volver a verlo | Personal interno | Media | Se muestra una vez por cuenta y rol, y se abre con "Ver tutorial" | ✅ |

### 3.8 Apoyo de IA

| ID | Requisito | Rol | Prioridad | Criterio de aceptación | Estado |
| :--- | :--- | :--- | :---: | :--- | :---: |
| RF-38 | Analizar el CV contra los requisitos de la oferta: puntaje orientativo, requisitos cumplidos o no, fortalezas, brechas, preguntas sugeridas y criterios | Analista | Media | La respuesta muestra criterios y la advertencia de revisión humana | ✅ |
| RF-39 | Anonimizar el CV antes de enviarlo a la IA (nombre, RUT, correo y teléfono) | Sistema | Alta | El texto enviado no contiene esos datos | ✅ |
| RF-40 | La IA **no** toma decisiones | Sistema | Alta | La IA no aprueba, rechaza, deriva ni cambia estados | ✅ |

---

## 4. Requisitos no funcionales

| ID | Categoría | Requisito | Cómo se verifica |
| :--- | :--- | :--- | :--- |
| RNF-01 | Seguridad | Toda ruta interna exige JWT válido (60 minutos) y el rol correcto; el servidor no guarda sesiones | Pruebas de integración 401/403 y demostración en Swagger |
| RNF-02 | Seguridad | Contraseñas guardadas con **BCrypt**; nunca en texto plano | Consulta a la tabla `usuarios` |
| RNF-03 | Privacidad | CV, informes y anotaciones fuera del frontend, con nombres UUID y descarga solo autorizada; protección contra rutas `../` | Pruebas de `ArchivoService` y de la API |
| RNF-04 | Privacidad | Los correos no adjuntan el CV y llevan solo la información necesaria | Revisión de plantillas en `NotificacionService` |
| RNF-05 | Privacidad | A la IA solo se envían el cargo, los requisitos y el texto del CV anonimizado; la clave de IA vive solo en el backend | Pruebas de `IaService` y `Anonimizador` |
| RNF-06 | Seguridad | Ninguna clave, token o `.env` real en el repositorio ni en los entregables comprimidos | `.gitignore`, `.env.example` vacíos y script `npm run empaquetar` |
| RNF-07 | Disponibilidad | Si Resend, Google o la IA fallan, el flujo principal continúa y se informa el error | Pruebas con servidores simulados (429, 5xx, sin clave) |
| RNF-08 | Usabilidad | Diseño adaptable a celular, tablet y computador, con identidad visual de AquaChile | Capturas del manual (incluida la vista en celular) |
| RNF-09 | Usabilidad | Mensajes de error específicos junto a cada campo y mensajes comprensibles ante fallas de la API | Pruebas de formularios y de `api.js` |
| RNF-10 | Accesibilidad | Formularios con etiquetas, colores acompañados de texto (por ejemplo, "2 atrasado(s)") y tutorial como diálogo accesible (`role="dialog"`, `aria-modal`) | Pruebas con React Testing Library que buscan por rol y por etiqueta |
| RNF-11 | Calidad | Cobertura de líneas ≥ 85 % en frontend y backend, por separado; el build falla si baja | `npm run coverage` y `mvn verify` (JaCoCo) |
| RNF-12 | Mantenibilidad | Backend en capas `controller → service → repository`; esquema versionado con Flyway; cambios por ramas y pull requests revisados | Repositorio y documento técnico |
| RNF-13 | Portabilidad | Ejecución local reproducible y despliegue con Docker (Render), MySQL administrado (Aiven) y Vercel | [Guía de despliegue](GUIA_DESPLIEGUE.md) |
| RNF-15 | Persistencia | Los CV, informes y anotaciones no se pierden en un despliegue sin disco persistente; el archivo y su registro se guardan en la misma transacción | Prueba de integración en modo `base-datos` y prueba manual con reinicio del backend |
| RNF-14 | Trazabilidad | Fechas de solicitud, derivación y cierre, responsable y bitácora por candidato | Bitácora y panel de jefatura |

---

## 5. Reglas de negocio

| ID | Regla |
| :--- | :--- |
| RN-01 | Un RUT solo puede tener una postulación activa. |
| RN-02 | Los estados avanzan en orden: Revisión → Aprobado → Derivado → Agendado → Finalizado, o Revisión → Rechazado. Cualquier salto responde 409. |
| RN-03 | Para derivar es obligatorio elegir un responsable. |
| RN-04 | Solo se puede agendar si el candidato fue derivado; un proceso cerrado no se agenda ni se reprograma. |
| RN-05 | Cada candidato tiene una sola reserva vigente; los cambios se hacen reprogramando la misma reserva. |
| RN-06 | El informe solo se sube con la entrevista agendada y el resultado guardado; después el proceso no se modifica. |
| RN-07 | Una oferta solo se cierra despublicada; una oferta cerrada no vuelve a publicarse ni recibe postulaciones. |
| RN-08 | La transcripción de la entrevista requiere la autorización del candidato. |
| RN-09 | Un caso está atrasado si lleva más días que el plazo configurado en la misma etapa y no está finalizado. |
| RN-10 | Las etapas de seguimiento agrupan estados: Pendiente (Revisión), En proceso (Aprobado, Derivado, Agendado) y Finalizada (Finalizado, Rechazado). |

---

## 6. Integraciones externas

| Servicio | Uso | Desde | Si falla o no está configurado |
| :--- | :--- | :--- | :--- |
| **Resend** | Correos de confirmación, aviso y cierre | Backend | El envío queda registrado como `ERROR` y el proceso continúa |
| **Google Calendar y Meet** | Crear y reprogramar la entrevista con invitaciones | Frontend, con la cuenta de Google del evaluador | Se muestra el error; la reserva solo se guarda si Google creó el evento |
| **Groq** (modelo qwen3) | Apoyo de IA para analizar el CV | Backend | La función responde "no configurada" o "límite alcanzado" (503) y el resto sigue funcionando |
| **Microsoft Entra ID** | Acceso corporativo | — | **Simulado** en esta versión; la migración real está documentada |

---

## 7. Trazabilidad con la pauta de la EFT

| Requisito de la pauta | Requisitos de esta ERS |
| :--- | :--- |
| 1 · Interfaz y experiencia de usuario | RNF-08, RNF-09, RNF-10, RF-36 |
| 2 · Validación de formularios | RF-01, RF-06, RF-08, RF-18, RF-20, RNF-09 |
| 3 · Portal público y gestión de ofertas | RF-01 a RF-05 |
| 4 · Postulación y creación automática de carpeta | RF-06 a RF-12a, RNF-15 |
| 5 · Correos y notificaciones con Resend | RF-24 a RF-26, RF-34 |
| 6 · Reserva con Google Calendar y Meet | RF-20 a RF-23 |
| 7 · Flujo interno y tablero Kanban | RF-13 a RF-19 |
| 8 · Dashboard para jefatura y gestión | RF-27 a RF-32 |
| 9 · Backend, base de datos y API REST | RNF-12, RN-01 a RN-10 |
| 10 · JWT, permisos y protección de información | RF-33, RF-36, RNF-01 a RNF-06 |
| 11 · IA responsable | RF-38 a RF-40, RNF-05 |
| 12 · Pruebas de frontend y backend | RNF-11 |
| 13 · GitHub, despliegue y mantenibilidad | RNF-12, RNF-13 |
| 14 · Acceso corporativo con Microsoft Entra ID | RF-34, RF-35 |
| 15 · Tutorial guiado | RF-37 |

---

## 8. Fuera de alcance y limitaciones conocidas

- **No** es un sistema productivo: es un prototipo académico con datos ficticios.
- **No** hay conexión real con Microsoft Entra ID ni con sistemas internos de AquaChile (Forms, Planner, SharePoint u otros).
- **No** se implementan microservicios: el backend es un monolito por decisión de alcance.
- El rechazo de una postulación todavía **no** envía correo (RF-25).
- En el despliegue, los archivos se guardan en MySQL (`ARCHIVOS_ALMACENAMIENTO=base-datos`) porque el plan gratuito de Render no tiene disco persistente. Para grandes volúmenes en producción conviene un almacenamiento de objetos privado (S3 o Azure Blob), que se agrega como otra implementación de `AlmacenamientoArchivos`.
- Resend, Google y Groq dependen de cuentas de demostración y de sus límites de uso gratuitos.
