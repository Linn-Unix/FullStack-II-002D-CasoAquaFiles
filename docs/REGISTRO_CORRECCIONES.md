# Registro de correcciones · AquaFiles

Este registro identifica las observaciones recibidas en las evaluaciones anteriores y de parte de AquaChile, el cambio con que se respondió a cada una, quién lo hizo y dónde se puede verificar. Las evidencias son pull requests del repositorio (`Linn-Unix/FullStack-II-002D-CasoAquaFiles`), pruebas automatizadas y documentos de `docs/`.

## 1. Observaciones de la Evaluación Parcial 3 (EA3)

Retroalimentación escrita de la presentación de EA3.

**Aspectos destacados (se mantienen):** presentación formal; recorrido desde el portal público hasta el trabajo del analista y del evaluador; carpeta identificada para el CV; derivación a un profesional responsable; demostración en Swagger de las respuestas 401, 403, 400 y 201; pruebas con cobertura separada (93,12 % frontend y 95,2 % backend en EA3); y trabajo sostenido de los tres integrantes con ramas y pull requests.

| Observación | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- |
| **Permanencia de los CV en el despliegue.** Los archivos se guardaban en el disco del backend y el plan gratuito de Render puede perderlos al reiniciar o redesplegar. Se pidió un almacenamiento persistente antes de usar la versión como solución estable. | Nueva capa de almacenamiento con dos modos. En el despliegue (`ARCHIVOS_ALMACENAMIENTO=base-datos`, activo en `render.yaml`) los CV, informes y anotaciones se guardan en MySQL (Aiven), con la ruta de la carpeta del postulante como clave y en la misma transacción que su registro. Se comprobó subiendo un CV, borrando el disco, reiniciando el backend y descargándolo idéntico. | Aolani Caiguan | PR #79 y #80 · `AlmacenamientoBaseDatosIntegracionTest`, `AlmacenamientoDiscoTest`, `AlmacenamientoBaseDatosTest` · [Documento técnico §7](DOCUMENTO_TECNICO.md#7-almacenamiento-de-cv-e-informes) · [Guía de despliegue](GUIA_DESPLIEGUE.md) · ERS RF-12a y RNF-15 |

## 2. Observaciones de AquaChile

### 2.1 Recomendaciones del cliente para la entrega final

La pauta de la EFT recoge las recomendaciones de AquaChile en las presentaciones de EA3 (25 de noviembre de 2026): gestión de evaluaciones psicolaborales, roles y permisos, seguimiento de jefatura, notificaciones, privacidad, explicación técnica y calidad de la presentación.

| Recomendación | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- |
| **Gestión de evaluaciones psicolaborales** | Tablero Kanban Pendiente → En proceso → Finalizada y bitácora de cada candidato (quién hizo qué y cuándo) | Renata Orellana | PR #74 · `KanbanBoard.test.jsx` · [Manual §5.3 y §5.4](MANUAL_USUARIO.md#53-tablero-kanban) |
| | Reserva de la entrevista en Google Calendar con Meet: fecha, hora y participantes; se guarda, se consulta y se reprograma | Aolani Caiguan | PR #71 · `ReservaServiceTest`, `AgendarGoogleCalendar.test.jsx` · [Manual §6.1 y §6.2](MANUAL_USUARIO.md#62-reprogramar-la-entrevista) |
| | Anotaciones o transcripción de la entrevista en la carpeta del postulante, con autorización del candidato, y notas escritas durante la entrevista | Renata Orellana · Aolani Caiguan | PR #75 y #81 · `ArchivoServiceTest`, `ArchivosCandidato.test.jsx` |
| **Roles y permisos** | Nuevo rol **Jefatura** de solo consulta: cualquier modificación le responde 403 | Aolani Caiguan | PR #70 · `ApiIntegracionTest.laJefaturaSoloConsultaIndicadoresYNoPuedeModificar` |
| | Correo corporativo `@aquachile.cl` obligatorio y acceso corporativo **simulado** (Microsoft Entra ID), más tutorial guiado por rol | Felipe Barra | PR #72 · [Documento técnico §5 y §13](DOCUMENTO_TECNICO.md#5-autenticación-jwt-sesión-y-permisos) |
| **Seguimiento de jefatura** | Panel de jefatura con postulaciones, pendientes, en proceso, entrevistas agendadas, finalizadas, carga por responsable, casos atrasados, gráficos y filtros | Aolani Caiguan | PR #70 · `PanelJefaturaServiceTest`, `JefaturaPage.test.jsx` · [Manual §7](MANUAL_USUARIO.md#7-jefatura) |
| **Notificaciones** | Correos con Resend: confirmación al postulante, aviso al analista, asignación al evaluador, entrevista agendada o reprogramada y cierre, con registro de cada envío | Felipe Barra | PR #68 · `ClienteResendTest`, `NotificacionServiceTest` |
| | Correos respetuosos de **rechazo** y de **avance** | Aolani Caiguan | PR #81 · `NotificacionServiceTest` |
| | **Destinatario de prueba autorizado** (`RESEND_DESTINATARIO_PRUEBAS`): en la demostración todos los correos van a una casilla del equipo y no a las direcciones `@aquachile.cl` ficticias | Aolani Caiguan | Este PR · `NotificacionServiceTest.enModoPruebaEnviaTodoALaCasillaAutorizadaYConservaElDestinatarioOriginal` |
| **Privacidad** | CV persistentes y privados en el despliegue (ver §1); autorización registrada para las transcripciones; los correos no adjuntan el CV; la IA recibe el CV anonimizado | Aolani Caiguan · Renata Orellana | PR #79, #75 y #68 · [ERS §4](ERS.md#4-requisitos-no-funcionales) |
| **Explicación técnica** | Especificación de requisitos (ERS) con trazabilidad a la pauta; documento técnico con roles, permisos, reservas, jefatura, bitácora y almacenamiento; manual con capturas de cada rol | Aolani Caiguan | PR #78 y #80 · [ERS](ERS.md) · [Documento técnico](DOCUMENTO_TECNICO.md) · [Manual](MANUAL_USUARIO.md) |

### 2.2 Indicaciones para la presentación

Indicaciones transmitidas por el docente a partir de la retroalimentación de AquaChile y Southbound en las presentaciones de EA3.

| Indicación | Cómo se aborda | Responsable | Evidencia |
| :--- | :--- | :--- | :--- |
| Usar un **video** de apoyo para no perder tiempo llenando formularios, pero con el sistema funcionando en vivo | Videos grabados del portal, del panel del analista, del evaluador y de la IA; Swagger, la base de datos y la carpeta se muestran en vivo | Felipe Barra · Aolani Caiguan · Renata Orellana | Guion y videos de la defensa (entrega en AVA) |
| **Narrar** la demostración: rol, sección y problema que resuelve | Guion con la narración de cada paso | Equipo | Guion de la defensa |
| **No mostrar el login** ni procesos repetitivos | Los videos parten con la sesión iniciada; el JWT se explica en Swagger | Equipo | Guion de la defensa |
| PPT breve, comunicación profesional, preparación técnica, vestimenta y puntualidad | Lámina inicial con el flujo completo, ensayos con cronómetro, lista de preparación previa | Equipo | PPT y guion de la defensa |

## 3. Correcciones detectadas por el equipo

Errores encontrados al probar el sistema completo con MySQL real y datos ficticios.

| Problema | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- |
| El postulante, que no tiene cuenta, veía la etiqueta "Postulante" y el botón "Cerrar sesión"; "Mi postulación" no aparecía sin sesión | El menú solo muestra rol y "Cerrar sesión" al personal interno, y "Mi postulación" queda visible hasta que alguien del personal inicia sesión | Aolani Caiguan | PR #63 y #65 · `AppNavbar.test.jsx` |
| `main` y `develop` se separaron (el logo entró directo a `main`) | Se integró `main` en `develop` resolviendo los conflictos; desde entonces todo entra por `develop` | Aolani Caiguan | PR #69 |
| La ficha del analista mostraba, y podía guardar, una observación de ejemplo en un candidato real con el mismo id | La ficha se identifica por id y RUT | Aolani Caiguan | PR #76 · `App.test.jsx` |
| Subir un archivo con tilde o ñ en el nombre (`cv_matías.pdf`) respondía error 500 en servidores sin UTF-8 | El nombre original se limpia como texto, sin `Path.of()` | Aolani Caiguan | PR #77 · `ArchivoServiceTest.aceptaNombresConTildesYEnie` |

## 4. Ajustes por la pauta de la Evaluación Final Transversal

Brechas encontradas al revisar el proyecto contra la pauta de la EFT.

| Requisito de la pauta | Brecha encontrada | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- | :--- |
| 7. Comunicar con respeto el avance, rechazo o cierre | Rechazar o mover una tarjeta en el Kanban no enviaba correo al postulante | Correos `POSTULACION_RECHAZADA` y `AVANCE_PROCESO`; el cierre desde la ficha también avisa | Aolani Caiguan | PR #81 · `CandidatoServiceEstadosTest`, `NotificacionServiceTest`, `ApiIntegracionTest.elAnalistaCreaEditaYRechazaCandidatos` |
| 4. Anotaciones o transcripción de la entrevista en tiempo real | Solo se podía subir un archivo después de la entrevista | Campo **Notas durante la entrevista** con borrador automático; se guarda como `.txt` en la carpeta privada | Aolani Caiguan | PR #81 · `ArchivosCandidato.test.jsx` |
| 5. Destinatarios de prueba autorizados | Los avisos internos iban a correos `@aquachile.cl` ficticios de un dominio real | `RESEND_DESTINATARIO_PRUEBAS` envía todo a una casilla autorizada del equipo | Aolani Caiguan | Este PR · `NotificacionServiceTest` |
| Entregables · Manual de usuario | El manual no explicaba el tablero Kanban ni la bitácora | Secciones 5.3 y 5.4 con capturas | Aolani Caiguan | Este PR · [Manual §5.3](MANUAL_USUARIO.md#53-tablero-kanban) |
| 12. Informe de pruebas reproducible | Las cifras del README, el informe y las evidencias quedaban desactualizadas con cada cambio | Cifras y evidencias regeneradas con la ejecución actual | Aolani Caiguan | PR #81 y este PR · `docs/evidencias/*.txt` |

## 5. Evaluación Parcial 2 (EA2)

No hay observaciones escritas de EA2 disponibles en el repositorio. Si el equipo las recibió, se agregan aquí con el mismo formato (observación, cambio, responsable y evidencia).
