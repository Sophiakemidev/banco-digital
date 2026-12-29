package com.sophiaakemi.banco.transferencia;

import com.sophiaakemi.banco.comum.Dinheiro;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import com.sophiaakemi.banco.conta.Conta;
import com.sophiaakemi.banco.conta.ContaRepository;
import com.sophiaakemi.banco.transacao.TransacaoRepository;
import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaRequest;
import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class TransferenciaService {
    private final ContaRepository contas;
    private final TransferenciaRepository transferencias;
    private final TransacaoRepository transacoes;
    private final TransactionTemplate tx;

    public TransferenciaService(ContaRepository contas, TransferenciaRepository transferencias,
            TransacaoRepository transacoes, TransactionTemplate tx) {
        this.contas = contas;
        this.transferencias = transferencias;
        this.transacoes = transacoes;
        this.tx = tx;
    }

    public TransferenciaResponse transferir(Long clienteId, String chaveIdempotencia, TransferenciaRequest req) {
        String chave = validarChave(chaveIdempotencia);
        BigDecimal valor = Dinheiro.validar(req.valor());
        try {
            return tx.execute(status -> executar(clienteId, chave, req, valor));
        } catch (DataIntegrityViolationException erro) {
            return tx.execute(status -> repeticao(clienteId, chave, req, valor)
                    .orElseThrow(() -> erro));
        }
    }

    private TransferenciaResponse executar(Long clienteId, String chave, TransferenciaRequest req,
            BigDecimal valor) {
        var anterior = repeticao(clienteId, chave, req, valor);
        if (anterior.isPresent()) {
            return anterior.get();
        }

        if (req.contaOrigem().equals(req.contaDestino())) {
            throw ErroDeNegocio.mesmaConta();
        }

        Conta origem = null;
        Conta destino = null;
        for (String numero : List.of(req.contaOrigem(), req.contaDestino()).stream().sorted().toList()) {
            Conta conta = contas.buscarParaAtualizar(numero).orElse(null);
            if (numero.equals(req.contaOrigem())) {
                origem = conta;
            } else {
                destino = conta;
            }
        }
        if (origem == null || !origem.pertenceA(clienteId)) {
            throw ErroDeNegocio.contaNaoEncontrada();
        }
        if (destino == null) {
            throw ErroDeNegocio.contaDestinoNaoEncontrada();
        }

        Transferencia transferencia = new Transferencia(clienteId, origem, destino, valor, req.descricao(), chave);
        var debito = origem.enviarTransferencia(transferencia);
        var credito = destino.receberTransferencia(transferencia);

        transferencias.save(transferencia);
        transacoes.saveAll(List.of(debito, credito));
        return TransferenciaResponse.de(transferencia, false);
    }

    private Optional<TransferenciaResponse> repeticao(Long clienteId, String chave,
            TransferenciaRequest req, BigDecimal valor) {
        return transferencias.findByClienteIdAndChaveIdempotencia(clienteId, chave).map(anterior -> {
            if (!anterior.mesmosDados(req.contaOrigem(), req.contaDestino(), valor)) {
                throw ErroDeNegocio.chaveReutilizada();
            }
            return TransferenciaResponse.de(anterior, true);
        });
    }

    private static String validarChave(String chave) {
        if (chave == null || chave.isBlank() || chave.length() > 80) {
            throw new ErroDeNegocio(HttpStatus.BAD_REQUEST, "CHAVE_IDEMPOTENCIA_OBRIGATORIA",
                    "Envie o cabeçalho Idempotency-Key (até 80 caracteres) para evitar transferências duplicadas.");
        }
        return chave.trim();
    }
}
