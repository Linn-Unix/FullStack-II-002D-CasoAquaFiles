package cl.aquachile.aquafiles.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.aquachile.aquafiles.entity.Bitacora;

public interface BitacoraRepository extends JpaRepository<Bitacora, Long> {

    List<Bitacora> findByCandidatoIdOrderByFechaDescIdDesc(Long candidatoId);
}
