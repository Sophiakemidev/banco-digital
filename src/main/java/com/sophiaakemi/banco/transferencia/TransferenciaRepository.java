package com.sophiaakemi.banco.transferencia;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransferenciaRepository extends JpaRepository<Transferencia, UUID> {

    @EntityGraph(attributePaths = {"origem", "destino"})
    Optional<Transferencia> findByClienteIdAndChaveIdempotencia(Long clienteId, String chaveIdempotencia);
}
