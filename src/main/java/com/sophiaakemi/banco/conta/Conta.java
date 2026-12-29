package com.sophiaakemi.banco.conta;

import com.sophiaakemi.banco.cliente.Cliente;
import com.sophiaakemi.banco.comum.Dinheiro;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import com.sophiaakemi.banco.transacao.TipoTransacao;
import com.sophiaakemi.banco.transacao.Transacao;
import com.sophiaakemi.banco.transferencia.Transferencia;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;

@Entity
@Table(name = "contas")
public class Conta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 8)
    private String numero;

    @Column(nullable = false, length = 4)
    private String agencia = "0001";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TipoConta tipo;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal saldo = BigDecimal.ZERO.setScale(2);

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Version
    private long versao;

    protected Conta() {
    }

    public Conta(String numero, TipoConta tipo, Cliente cliente) {
        this.numero = numero;
        this.tipo = tipo;
        this.cliente = cliente;
    }

    public Transacao depositar(BigDecimal valor, String descricao) {
        BigDecimal valido = Dinheiro.validar(valor);
        saldo = saldo.add(valido);
        return new Transacao(this, TipoTransacao.DEPOSITO, valido, saldo, descricao, null);
    }

    public Transacao sacar(BigDecimal valor, String descricao) {
        BigDecimal valido = Dinheiro.validar(valor);
        debitar(valido);
        return new Transacao(this, TipoTransacao.SAQUE, valido, saldo, descricao, null);
    }

    public Transacao enviarTransferencia(Transferencia transferencia) {
        debitar(transferencia.getValor());
        return new Transacao(this, TipoTransacao.TRANSFERENCIA_ENVIADA, transferencia.getValor(), saldo,
                transferencia.getDescricao(), transferencia);
    }

    public Transacao receberTransferencia(Transferencia transferencia) {
        saldo = saldo.add(transferencia.getValor());
        return new Transacao(this, TipoTransacao.TRANSFERENCIA_RECEBIDA, transferencia.getValor(), saldo,
                transferencia.getDescricao(), transferencia);
    }

    public boolean pertenceA(Long clienteId) {
        return cliente.getId().equals(clienteId);
    }

    private void debitar(BigDecimal valor) {
        if (saldo.compareTo(valor) < 0) {
            throw ErroDeNegocio.saldoInsuficiente();
        }
        saldo = saldo.subtract(valor);
    }

    public Long getId() {
        return id;
    }

    public String getNumero() {
        return numero;
    }

    public String getAgencia() {
        return agencia;
    }

    public TipoConta getTipo() {
        return tipo;
    }

    public BigDecimal getSaldo() {
        return saldo;
    }

    public Cliente getCliente() {
        return cliente;
    }
}
