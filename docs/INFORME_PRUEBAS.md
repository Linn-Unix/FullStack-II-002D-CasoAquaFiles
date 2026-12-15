# Informe de pruebas · AquaFiles

## Resumen

| Proyecto | Herramientas | Pruebas | Cobertura de líneas | Mínimo exigido |
| :--- | :--- | :---: | :---: | :---: |
| **Frontend** | Vitest + React Testing Library + user-event + `@vitest/coverage-v8` | **140** en 28 archivos | **92,54 %** | 85 % ✅ |
| **Backend** | JUnit 5 + Mockito + MockMvc + JaCoCo | **111** en 21 clases | **96,29 %** | 85 % ✅ |

Las dos coberturas se miden por separado y cada proyecto **falla automáticamente** si sus líneas cubiertas bajan del 85 %:
- Frontend: `thresholds` en `vite.config.ts`.
- Backend: regla `check` de JaCoCo en `backend/pom.xml`.

Las pruebas usan solo **datos ficticios** y **CV de prueba**.

---

## 1. Cómo reproducir las pruebas

### Frontend (raíz del repositorio)

```bash
npm install
npm run test:run      # ejecuta las 140 pruebas
npm run coverage      # pruebas + reporte de cobertura (coverage/index.html)
```

### Backend

```bash
cd backend
mvn test              # ejecuta las 111 pruebas y genera target/site/jacoco/index.html
mvn verify            # además comprueba el mínimo de 85 %
```

> El backend **no necesita MySQL** para las pruebas: el perfil `test` (`src/test/resources/application-test.yml`) usa **H2 en memoria en modo MySQL** y aplica las migraciones Flyway disponibles (V1 a V13).

---

## 2. Resultados del frontend

Resultado actualizado: [evidencias/pruebas-frontend.txt](evidencias/pruebas-frontend.txt).

| Archivo | Pruebas | Qué prueba |
| :--- | :---: | :--- |
| `src/App.test.jsx` | 35 | Rutas, login, acceso por rol, flujo analista → evaluador, vista del postulante, integración con la API simulada |
| `src/pages/DashboardPage.test.jsx` | 2 | Indicadores, una sola petición si los datos no cambian, error de la API |
| `src/pages/JefaturaPage.test.jsx` | 4 | Indicadores, gráficos, carga por responsable y casos atrasados sin botones para modificar; filtros y errores |
| `src/pages/LoginPage.test.jsx` | 1 | Acceso corporativo simulado: elige una cuenta y obtiene la sesión JWT del backend |
| `src/pages/OfertasAdminPage.test.jsx` | 5 | Listar, crear con validaciones, editar, publicar, despublicar, cerrar y eliminar ofertas |
| `src/pages/PortalOfertasPage.test.jsx` | 3 | Portal sin sesión, filtro por categoría, modalidad y texto, sin resultados y error |
| `src/pages/DetalleOfertaPage.test.jsx` | 4 | Detalle completo, postular con CV, error del backend, oferta no publicada |
| `src/components/ArchivosCandidato.test.jsx` | 7 | Carpeta del CV, descarga con token, errores, anotaciones con autorización y notas escritas durante la entrevista (borrador y archivo .txt) |
| `src/components/KanbanBoard.test.jsx` | 2 | Mueve la tarjeta solo cuando la API confirma la transición y explica las transiciones inválidas |
| `src/components/BitacoraCandidato.test.jsx` | 2 | Acciones registradas por candidato y aviso cuando no hay sesión |
| `src/components/NotificacionesTable.test.jsx` | 3 | Historial de correos con destinatario, evento, estado y detalle; vacío y error |
| `src/components/TutorialGuiado.test.jsx` | 3 | Recorrido en la primera visita, pasos por rol y guía de solo consulta para jefatura |
| `src/components/AppNavbar.test.jsx` | 7 | Navegación y opciones disponibles según sesión y rol |
| `src/components/ApoyoIa.test.jsx` | 3 | Panel de IA: sin sesión, sugerencia con criterios y advertencia, IA no configurada |
| `src/components/AgendarGoogleCalendar.test.jsx` | 7 | Sin configurar, evento con Meet, reserva guardada y reprogramada, invitados validados y errores |
| `src/components/FormularioPostulacion.test.jsx` | 2 | Errores de validación y envío correcto |
| `src/components/ConsultaPostulacion.test.jsx` | 4 | RUT inválido, no encontrado, sin formato y búsqueda en el servidor |
| `src/components/CandidatoCard.test.jsx` | 1 | Componente con props |
| `src/components/EstadoBadge.test.jsx` | 1 | Color del estado |
| `src/services/api.test.js` | 5 | Token, mensajes de validación, sesión vencida, 403 y backend apagado |
| `src/services/authService.test.js` | 2 | Login correcto e incorrecto |
| `src/services/candidatosApi.test.js` | 3 | Filtros, consulta pública y bitácora del candidato |
| `src/services/evaluacionesService.test.js` | 2 | Listar y guardar evaluaciones |
| `src/services/reservasService.test.js` | 2 | Consultar, crear y reprogramar la reserva |
| `src/services/googleCalendar.test.js` | 5 | Evento de 30 min con Meet, token de Google, fechas pasadas, cancelación y errores |
| `src/utils/candidatos.test.js` | 11 | Búsqueda, filtros, indicadores y etapas |
| `src/utils/ofertas.test.js` | 6 | Validación de ofertas, sueldo y listas |
| `src/utils/validaciones.test.js` | 8 | RUT, correo, teléfono y archivo de CV |

**Pruebas funcionales de interfaz.** Las pruebas de páginas y de `App` renderizan la aplicación con **React Testing Library** y la usan como una persona, con **user-event**: escriben, eligen opciones, suben archivos y hacen clic. Para no depender del backend, `src/test/simularApi.js` reemplaza `fetch` y responde como la API real.

### Cobertura del frontend

| Métrica | Resultado |
| :--- | :---: |
| Líneas | **92,54 %** |
| Sentencias | 91,05 % |
| Funciones | 89,92 % |
| Ramas | 87,47 % |

Resultados de la ejecución: [`evidencias/cobertura-frontend.txt`](evidencias/cobertura-frontend.txt). El detalle por archivo se genera en `coverage/index.html` al ejecutar `npm run coverage`.

---

## 3. Resultados del backend

Resultado actualizado: [evidencias/pruebas-backend.txt](evidencias/pruebas-backend.txt).

| Clase | Pruebas | Tipo | Qué prueba |
| :--- | :---: | :--- | :--- |
| `integracion.ApiIntegracionTest` | 14 | Integración (MockMvc + H2) | Flujos HTTP, autorización de anotaciones, cierre de ofertas, control de acceso y registro del correo de rechazo |
| `integracion.AlmacenamientoBaseDatosIntegracionTest` | 1 | Integración (MockMvc + H2) | El CV queda en la base de datos con la ruta de su carpeta |
| `service.IaServiceTest` | 4 | Unitaria | Datos anonimizados enviados a la IA, lectura del JSON, requisitos, puntaje 0–100, sin clave |
| `service.ClienteGroqTest` | 5 | Unitaria (servidor simulado) | Modelo, parámetros y clave enviados a Groq; límite gratuito (429), errores y respuesta vacía |
| `util.AnonimizadorTest` | 3 | Unitaria | Quita nombre (con o sin tildes), RUT, correo y teléfono |
| `service.OfertaServiceTest` | 11 | Unitaria | Crear, validar sueldo, publicar, despublicar, cerrar, editar, eliminar y portal |
| `service.ArchivoServiceTest` | 13 | Unitaria | Carpeta, formatos, tamaño, consentimiento, permisos, CV, descarga, borrado y lectura |
| `almacenamiento.AlmacenamientoDiscoTest` | 2 | Unitaria | Guarda, lee y elimina dentro de la carpeta del postulante; bloquea rutas fuera del directorio |
| `almacenamiento.AlmacenamientoBaseDatosTest` | 2 | Unitaria | Guarda el contenido en MySQL con la ruta de la carpeta como clave; lee y elimina |
| `service.CandidatoServiceEstadosTest` | 11 | Unitaria | Transiciones de estado, derivar con responsable y correos de rechazo, avance y cierre (aprobar no envía correo) |
| `service.CandidatoServicePostulacionTest` | 5 | Unitaria | Postulación, RUT duplicado y oferta publicada, despublicada o cerrada |
| `service.AuthServiceTest` | 5 | Unitaria | Login, dominio corporativo y autenticación |
| `service.ClienteResendTest` | 4 | Unitaria (servidor simulado) | Envío de correos y tratamiento de errores |
| `service.NotificacionServiceTest` | 7 | Unitaria | Confirmación, aviso al analista, rechazo respetuoso, avance a entrevista, envío a la casilla de prueba autorizada y registro de errores de Resend |
| `service.EvaluacionServiceTest` | 4 | Unitaria | Fecha, resultado e informe |
| `service.UsuarioServiceTest` | 5 | Unitaria | BCrypt, usuarios repetidos y lista de evaluadores |
| `service.PanelJefaturaServiceTest` | 4 | Unitaria | Indicadores, filtros y casos atrasados |
| `service.ReservaServiceTest` | 5 | Unitaria | Creación, consulta y reprogramación de reservas |
| `util.RutUtilTest` | 3 | Unitaria | Validación y formato del RUT |
| `entity.EstadoCandidatoTest` | 2 | Unitaria | Estados visibles para el postulante |
| `AquaFilesApplicationTests` | 1 | Integración | La aplicación arranca con las migraciones |

### Cobertura del backend

| Paquete | Líneas cubiertas |
| :--- | :---: |
| `config` | 100,0 % |
| `security` | 100,0 % |
| `entity` | 98,7 % |
| `dto` | 98,3 % |
| `util` | 98,3 % |
| `service` | 95,5 % |
| `controller` | 94,8 % |
| `exception` | 91,2 % |
| `almacenamiento` | 88,2 % |
| **Total** | **96,29 %** (1480/1537) |

Detalle: [`evidencias/cobertura-backend.txt`](evidencias/cobertura-backend.txt) · Resultado de ejecución: [`evidencias/pruebas-backend.txt`](evidencias/pruebas-backend.txt).

---

## 4. Escenarios exigidos por la pauta

| Escenario (punto 10.b) | Frontend | Backend |
| :--- | :--- | :--- |
| Login y autorización | `App.test.jsx` (login, contraseña incorrecta, acceso restringido por rol) · `authService.test.js` · `api.test.js` (401 y 403) | `ApiIntegracionTest`: login, 401 sin token o con token falso, 403 por rol, renovación |
| Publicación y filtrado de ofertas | `OfertasAdminPage.test.jsx` · `PortalOfertasPage.test.jsx` | `OfertaServiceTest` · `ApiIntegracionTest.elAnalistaPublicaUnaOferta…` |
| Cierre de oferta | `OfertasAdminPage.test.jsx` | `OfertaServiceTest` · `ApiIntegracionTest.ofertaCerradaRegistraMotivoYRechazaNuevasPostulaciones` |
| Postulación y adjunto de CV | `DetalleOfertaPage.test.jsx` · `FormularioPostulacion.test.jsx` | `ArchivoServiceTest` · `ApiIntegracionTest.flujoCompleto…` (carpeta, segundo CV 409, `.exe` 400) |
| Anotaciones autorizadas | `ArchivosCandidato.test.jsx` | `ArchivoServiceTest` · `ApiIntegracionTest.anotacionesRequierenAutorizacionYSoloElAnalistaOEvaluadorAsignadoDescarga` |
| Validaciones | `validaciones.test.js` · `ofertas.test.js` · formularios | `ApiIntegracionTest.laOfertaValidaSusCampos` (400 con campos, JSON inválido) |
| Cambio de estados | `App.test.jsx` (aprobar, rechazar, derivar con responsable) · `KanbanBoard.test.jsx` | `CandidatoServiceEstadosTest` · `ApiIntegracionTest` (salto de etapa 409) |
| Correos con Resend (confirmación, asignación, entrevista, rechazo, avance y cierre) | `NotificacionesTable.test.jsx` | `NotificacionServiceTest` · `ClienteResendTest` · `CandidatoServiceEstadosTest` · `ApiIntegracionTest.elAnalistaCreaEditaYRechazaCandidatos` (rechazo registrado) |
| Flujo integrado | `App.test.jsx`: analista → evaluador → postulante | `ApiIntegracionTest.flujoCompletoDesdeLaPostulacionHastaElInforme` |
| IA con revisión humana | `ApoyoIa.test.jsx` | `IaServiceTest` · `ClienteGroqTest` · `AnonimizadorTest` |

---

## 5. Prueba manual de extremo a extremo

Además de las pruebas automáticas, se recorrió el sistema completo en el navegador, con **MySQL, el backend y el frontend reales**:

| Paso | Resultado |
| :--- | :--- |
| Postular desde el portal con CV | ✅ `201`, CV guardado en `uploads/maria-jose-nunez-1/` |
| Analista ve la postulación y descarga el CV | ✅ |
| Aprobar y derivar con responsable "Andrea Vidal" | ✅ El Dashboard muestra el responsable |
| Evaluador agenda, guarda el resultado y sube el informe | ✅ Estado Finalizado |
| Postulante consulta por RUT | ✅ Ve la fecha y el estado general, sin datos internos |
| Sin sesión: listar archivos y subir un segundo CV | ✅ `401` y `409` |
| Errores de JavaScript en el navegador | ✅ Ninguno |
| Apoyo de IA con un servidor que imita a Groq | ✅ Groq recibe cargo, requisitos y CV sin nombre, RUT, correo ni teléfono; la ficha muestra puntaje, requisitos, criterios y advertencia |

Las capturas de esa prueba están en el [Manual de usuario](MANUAL_USUARIO.md).

---

## 6. Evidencias con servicios reales (Resend y Google Calendar)

Las pruebas automáticas usan servidores simulados, para no depender de claves ni gastar envíos. La pauta pide además **evidencia de notificaciones y agendamiento reales** con cuentas de prueba. El procedimiento:

1. **Resend.** En `backend/.env` configurar `RESEND_API_KEY`, `RESEND_FROM_EMAIL` (por ejemplo, `onboarding@resend.dev`) y `RESEND_DESTINATARIO_PRUEBAS` con el correo del equipo. Postular con datos ficticios y rechazar o avanzar el proceso.
   - Guardar una captura del **correo recibido** (`evidencias/correo-resend.png`), con el asunto `[Prueba · para …]`.
   - Guardar una captura de la tabla **Notificaciones** del dashboard con el estado **Enviado** (`evidencias/notificaciones-enviadas.png`).
2. **Google Calendar y Meet.** Con `VITE_GOOGLE_CLIENT_ID` configurado y la cuenta en *Usuarios de prueba*, crear la entrevista desde la ficha del evaluador y luego reprogramarla.
   - Guardar una captura del **evento en Google Calendar** con el enlace de Meet y los invitados (`evidencias/evento-calendar.png`).
   - Guardar una captura de la **reserva guardada** en la ficha, con estado **Reprogramada** (`evidencias/reserva-reprogramada.png`).

Las claves se guardan solo en los archivos `.env` locales o en las variables de Render y Vercel, nunca en el repositorio.

## 7. Credenciales ficticias de prueba

| Usuario | Contraseña | Rol |
| :--- | :--- | :--- |
| `analista` | `aqua123` | Analista de Reclutamiento |
| `evaluador` | `aqua123` | Profesional Evaluador |
| `evaluadora` | `aqua123` | Profesional Evaluador |

RUT ficticios usados en la demostración: `15.678.432-K`, `19.876.543-0`, `18.923.456-2`, `17.345.678-6`.
