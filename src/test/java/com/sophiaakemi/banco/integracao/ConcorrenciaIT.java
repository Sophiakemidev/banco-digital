package com.sophiaakemi.banco.integracao;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.sophiaakemi.banco.comum.ErroDeNegocio;
import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaRequest;
import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaResponse;
import com.sophiaakemi.banco.transferencia.TransferenciaService;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class ConcorrenciaIT extends TesteDeIntegracao {
    @Autowired
    private TransferenciaService transferencias;

    private Long clienteDaConta(String conta) {
        return jdbc.queryForObject("select cliente_id from contas where numero = ?", Long.class, conta);
    }

    @Test
    @DisplayName("10 transferências simultâneas de R$ 20,00 com R$ 100,00 de saldo: exatamente 5 passam")
    void transferenciasSimultaneasNaoDeixamSaldoNegativo() throws Exception {
        String ana = cadastrar("ana@exemplo.com");
        String origem = abrirConta(ana);
        depositar(ana, origem, "100.00");
        String destino = abrirConta(cadastrar("bruno@exemplo.com"));
        Long clienteId = clienteDaConta(origem);

        List<Callable<Boolean>> tarefas = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            String chave = "simultanea-" + i;
            tarefas.add(() -> {
                try {
                    transferencias.transferir(clienteId, chave,
                            new TransferenciaRequest(origem, destino, new BigDecimal("20.00"), null));
                    return true;
                } catch (ErroDeNegocio e) {
                    return false;
                }
            });
        }

        long aceitas = executarJuntas(tarefas).stream().filter(Boolean::booleanValue).count();

        assertThat(aceitas).isEqualTo(5);
        assertThat(saldoNoBanco(origem)).isEqualByComparingTo("0.00");
        assertThat(saldoNoBanco(destino)).isEqualByComparingTo("100.00");
    }

    @Test
    @DisplayName("a mesma transferência enviada duas vezes ao mesmo tempo é executada uma vez e as duas recebem o mesmo resultado")
    void duplicadaSimultanea() throws Exception {
        String ana = cadastrar("ana@exemplo.com");
        String origem = abrirConta(ana);
        depositar(ana, origem, "100.00");
        String destino = abrirConta(cadastrar("bruno@exemplo.com"));
        Long clienteId = clienteDaConta(origem);

        Callable<TransferenciaResponse> mesmaTransferencia = () -> transferencias.transferir(clienteId,
                "clique-duplo", new TransferenciaRequest(origem, destino, new BigDecimal("30.00"), null));

        List<TransferenciaResponse> respostas = executarJuntas(List.of(mesmaTransferencia, mesmaTransferencia));

        assertThat(respostas.get(0).id()).isEqualTo(respostas.get(1).id());
        assertThat(respostas).extracting(TransferenciaResponse::repeticao).containsExactlyInAnyOrder(false, true);

        assertThat(saldoNoBanco(origem)).isEqualByComparingTo("70.00");
        assertThat(quantidade("transferencias")).isEqualTo(1);
        String extrato = extrato(ana, origem).andReturn().getResponse().getContentAsString();
        assertThat((Integer) JsonPath.read(extrato, "$.totalTransacoes")).isEqualTo(2);
    }

    private static <T> List<T> executarJuntas(List<Callable<T>> tarefas) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(tarefas.size());
        try {
            List<T> resultados = new ArrayList<>();
            for (Future<T> futuro : pool.invokeAll(tarefas)) {
                resultados.add(futuro.get());
            }
            return resultados;
        } finally {
            pool.shutdown();
            pool.awaitTermination(10, TimeUnit.SECONDS);
        }
    }
}
