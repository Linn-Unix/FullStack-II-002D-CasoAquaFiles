import { ROLES } from './roles'

export const TUTORIALES = {
  [ROLES.SUPERVISOR]: [
    { titulo: 'Revisa las postulaciones', descripcion: 'En Reclutamiento puedes buscar solicitudes, revisar antecedentes y mantener los datos del candidato.' },
    { titulo: 'Administra las ofertas', descripcion: 'Crea, edita y publica ofertas para que aparezcan en el portal de empleos.' },
    { titulo: 'Avanza el proceso', descripcion: 'Aprueba o rechaza la revisión técnica y deriva a un evaluador activo cuando corresponda.' },
    { titulo: 'Consulta el dashboard', descripcion: 'Revisa indicadores, tiempos promedio y distribución de solicitudes por cargo y ubicación.' },
    { titulo: 'Revisa las notificaciones', descripcion: 'El dashboard muestra los últimos correos enviados o fallidos. Un fallo de correo queda registrado y no detiene el proceso.' },
  ],
  [ROLES.PSICOLOGO]: [
    { titulo: 'Revisa los casos asignados', descripcion: 'En Evaluaciones encontrarás los candidatos derivados a tu responsabilidad.' },
    { titulo: 'Consulta los antecedentes', descripcion: 'Revisa el CV y las observaciones del analista antes de la entrevista.' },
    { titulo: 'Agenda la entrevista', descripcion: 'Elige una fecha para informar al candidato. Si cambia, actualízala para que el aviso refleje la nueva fecha.' },
    { titulo: 'Coordina la reunión', descripcion: 'Si lo necesitas, puedes crear un evento de Google Calendar con Meet desde la ficha.' },
    { titulo: 'Registra y cierra', descripcion: 'Guarda el resultado y las observaciones; al subir el informe final, el proceso queda cerrado.' },
  ],
}
