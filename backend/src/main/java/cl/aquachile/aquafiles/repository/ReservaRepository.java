package cl.aquachile.aquafiles.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import cl.aquachile.aquafiles.entity.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Long> {

    Optional<Reserva> findByCandidatoId(Long candidatoId);

    boolean existsByCandidatoId(Long candidatoId);
}
