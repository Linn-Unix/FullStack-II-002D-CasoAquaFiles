package cl.aquachile.aquafiles.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.aquachile.aquafiles.entity.Notificacion;

public interface NotificacionRepository extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findTop100ByOrderByFechaCreacionDesc();
}
