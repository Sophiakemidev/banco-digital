package com.sophiaakemi.banco.transacao;

import java.time.OffsetDateTime;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransacaoRepository extends JpaRepository<Transacao, Long> {

    Page<Transacao> findByContaIdAndCriadaEmBetweenOrderByCriadaEmDescIdDesc(Long contaId, OffsetDateTime de,
            OffsetDateTime ate, Pageable pagina);

    long countByContaId(Long contaId);
}
