package cl.aquachile.aquafiles.entity;

// Roles del personal interno. El postulante no tiene cuenta.
public enum Rol {
    ANALISTA,
    EVALUADOR,
    // Jefatura: solo consulta indicadores; no puede modificar candidatos ni evaluaciones.
    JEFATURA
}