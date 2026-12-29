package com.sophiaakemi.banco.demo;

import com.sophiaakemi.banco.cliente.Cliente;
import com.sophiaakemi.banco.cliente.ClienteRepository;
import com.sophiaakemi.banco.conta.Conta;
import com.sophiaakemi.banco.conta.ContaRepository;
import com.sophiaakemi.banco.conta.TipoConta;
import com.sophiaakemi.banco.transacao.TransacaoRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

@Configuration
@Profile("demo")
class DadosDeDemonstracao {
    private static final Logger log = LoggerFactory.getLogger(DadosDeDemonstracao.class);

    @Bean
    ApplicationRunner carregarDemo(ClienteRepository clientes, ContaRepository contas, TransacaoRepository transacoes,
            PasswordEncoder senhas, TransactionTemplate tx) {
        return args -> tx.executeWithoutResult(status -> {
            if (clientes.existsByEmail("ana@exemplo.com")) {
                return;
            }
            String senha = senhas.encode("senha-demo-123");
            Cliente ana = clientes.save(new Cliente("Ana Souza", "52998224725", "ana@exemplo.com", senha));
            Cliente bruno = clientes.save(new Cliente("Bruno Lima", "11144477735", "bruno@exemplo.com", senha));

            Conta contaAna = contas.save(new Conta("10000001", TipoConta.CORRENTE, ana));
            Conta contaBruno = contas.save(new Conta("20000002", TipoConta.CORRENTE, bruno));
            transacoes.save(contaAna.depositar(new BigDecimal("100.00"), "Depósito inicial"));
            transacoes.save(contaBruno.depositar(new BigDecimal("50.00"), "Depósito inicial"));
            log.info("Dados de demonstração criados: ana@exemplo.com (conta 10000001) e bruno@exemplo.com (conta 20000002)");
        });
    }
}
