package com.sophiaakemi.banco.transferencia;

import com.sophiaakemi.banco.conta.Conta;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "transferencias")
public class Transferencia {
    @Id
    private UUID id = UUID.randomUUID();

    @Column(name = "cliente_id", nullable = false)
    private Long clienteId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_origem_id")
    private Conta origem;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conta_destino_id")
    private Conta destino;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal valor;

    @Column(length = 140)
    private String descricao;

    @Column(name = "chave_idempotencia", nullable = false, length = 80)
    private String chaveIdempotencia;

    @Column(name = "criada_em", nullable = false)
    private OffsetDateTime criadaEm = OffsetDateTime.now();

    protected Transferencia() {
    }

    public Transferencia(Long clienteId, Conta origem, Conta destino, BigDecimal valor, String descricao,
            String chaveIdempotencia) {
        this.clienteId = clienteId;
        this.origem = origem;
        this.destino = destino;
        this.valor = valor;
        this.descricao = descricao;
        this.chaveIdempotencia = chaveIdempotencia;
    }

    public boolean mesmosDados(String numeroOrigem, String numeroDestino, BigDecimal outroValor) {
        return origem.getNumero().equals(numeroOrigem)
                && destino.getNumero().equals(numeroDestino)
                && valor.compareTo(outroValor) == 0;
    }

    public UUID getId() {
        return id;
    }

    public Conta getOrigem() {
        return origem;
    }

    public Conta getDestino() {
        return destino;
    }

    public BigDecimal getValor() {
        return valor;
    }

    public String getDescricao() {
        return descricao;
    }

    public OffsetDateTime getCriadaEm() {
        return criadaEm;
    }
}
