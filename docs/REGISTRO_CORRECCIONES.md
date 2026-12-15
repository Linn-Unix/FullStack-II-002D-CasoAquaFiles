# Registro de correcciones · AquaFiles

Este registro resume las observaciones correctivas recibidas y los cambios asociados. A la fecha de esta actualización no se compartieron observaciones verificables de EA2, EA3 ni AquaChile; por lo tanto, no se atribuyen correcciones ni evidencias a esas fuentes.

| Fuente | Observación recibida | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- | :--- |
| EA2 | No se proporcionaron observaciones correctivas. | Pendiente de recibir comentarios accionables. | Renata Orellana | No aplica: no hay cambio asociado. |
| EA3 | No se proporcionaron observaciones correctivas. | Pendiente de recibir comentarios accionables. | Renata Orellana | No aplica: no hay cambio asociado. |
| AquaChile | No se proporcionaron observaciones correctivas. | Pendiente de recibir comentarios accionables. | Renata Orellana | No aplica: no hay cambio asociado. |

## Ajustes por la pauta de la Evaluación Final Transversal

Cambios hechos al revisar el proyecto contra la pauta de la EFT (no corresponden a observaciones de EA2, EA3 ni AquaChile).

| Requisito de la pauta | Brecha encontrada | Cambio realizado | Responsable | Evidencia |
| :--- | :--- | :--- | :--- | :--- |
| 7. Comunicar con respeto el avance, rechazo o cierre | Rechazar o mover una tarjeta en el Kanban no enviaba correo al postulante (RF-25 pendiente) | Correos `POSTULACION_RECHAZADA` y `AVANCE_PROCESO`; el cierre desde la ficha también avisa | Aolani Caiguan | `CandidatoServiceEstadosTest`, `NotificacionServiceTest`, `ApiIntegracionTest.elAnalistaCreaEditaYRechazaCandidatos` |
| 4. Anotaciones o transcripción de la entrevista en tiempo real | Solo se podía subir un archivo después de la entrevista | Campo **Notas durante la entrevista** con borrador automático; se guarda como `.txt` en la carpeta privada | Aolani Caiguan | `ArchivosCandidato.test.jsx` |
| 12. Informe de pruebas reproducible | Las cifras del README, el informe y las evidencias estaban desactualizadas | Cifras y evidencias regeneradas con la ejecución actual | Aolani Caiguan | `docs/evidencias/*.txt` |

Se informó el comentario «felicitaciones», de origen no especificado. Es un comentario positivo y no genera una corrección ni se atribuye a EA2, EA3 o AquaChile.
