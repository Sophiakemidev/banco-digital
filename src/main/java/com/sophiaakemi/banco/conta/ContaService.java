package com.sophiaakemi.banco.conta;

import com.sophiaakemi.banco.cliente.ClienteRepository;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import com.sophiaakemi.banco.conta.ContaDtos.ExtratoResponse;
import com.sophiaakemi.banco.conta.ContaDtos.TransacaoResponse;
import com.sophiaakemi.banco.transacao.Transacao;
import com.sophiaakemi.banco.transacao.TransacaoRepository;
import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContaService {
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final ContaRepository contas;
    private final TransacaoRepository transacoes;
    private final ClienteRepository clientes;
    private final ZoneId fuso;

    public ContaService(ContaRepository contas, TransacaoRepository transacoes, ClienteRepository clientes,
            @Value("${banco.fuso-horario}") String fuso) {
        this.contas = contas;
        this.transacoes = transacoes;
        this.clientes = clientes;
        this.fuso = ZoneId.of(fuso);
    }

    @Transactional
    public Conta abrir(Long clienteId, TipoConta tipo) {
        var cliente = clientes.getReferenceById(clienteId);
        return contas.save(new Conta(gerarNumeroUnico(), tipo, cliente));
    }

    @Transactional(readOnly = true)
    public List<Conta> listar(Long clienteId) {
        return contas.findByClienteIdOrderById(clienteId);
    }

    @Transactional(readOnly = true)
    public Conta buscarDoCliente(Long clienteId, String numero) {
        return contas.findByNumero(numero)
                .filter(conta -> conta.pertenceA(clienteId))

                .orElseThrow(ErroDeNegocio::contaNaoEncontrada);
    }

    @Transactional
    public Transacao depositar(Long clienteId, String numero, BigDecimal valor, String descricao) {
        Conta conta = travarDoCliente(clienteId, numero);
        return transacoes.save(conta.depositar(valor, descricao));
    }

    @Transactional
    public Transacao sacar(Long clienteId, String numero, BigDecimal valor, String descricao) {
        Conta conta = travarDoCliente(clienteId, numero);
        return transacoes.save(conta.sacar(valor, descricao));
    }

    @Transactional(readOnly = true)
    public ExtratoResponse extrato(Long clienteId, String numero, LocalDate de, LocalDate ate, int pagina,
            int tamanho) {
        Conta conta = buscarDoCliente(clienteId, numero);
        LocalDate fim = ate != null ? ate : LocalDate.now(fuso);
        LocalDate inicio = de != null ? de : fim.minusDays(30);
        if (inicio.isAfter(fim)) {
            throw new ErroDeNegocio(HttpStatus.BAD_REQUEST, "PERIODO_INVALIDO",
                    "A data inicial precisa ser anterior à final.");
        }
        Page<Transacao> resultado = transacoes.findByContaIdAndCriadaEmBetweenOrderByCriadaEmDescIdDesc(
                conta.getId(),

                inicio.atStartOfDay(fuso).toOffsetDateTime(),
                fim.plusDays(1).atStartOfDay(fuso).toOffsetDateTime().minusNanos(1),
                PageRequest.of(Math.max(pagina, 0), Math.clamp(tamanho, 1, 100)));
        return new ExtratoResponse(conta.getNumero(), conta.getSaldo(),
                resultado.map(TransacaoResponse::de).getContent(), resultado.getNumber(),
                resultado.getTotalPages(), resultado.getTotalElements());
    }

    private Conta travarDoCliente(Long clienteId, String numero) {
        return contas.buscarParaAtualizar(numero)
                .filter(conta -> conta.pertenceA(clienteId))
                .orElseThrow(ErroDeNegocio::contaNaoEncontrada);
    }

    private String gerarNumeroUnico() {
        String numero;
        do {
            numero = String.format("%08d", ALEATORIO.nextInt(100_000_000));
        } while (contas.existsByNumero(numero));
        return numero;
    }
}
