package com.sophiaakemi.banco.conta;

import com.sophiaakemi.banco.conta.ContaDtos.ContaResponse;
import com.sophiaakemi.banco.conta.ContaDtos.ExtratoResponse;
import com.sophiaakemi.banco.conta.ContaDtos.NovaContaRequest;
import com.sophiaakemi.banco.conta.ContaDtos.OperacaoRequest;
import com.sophiaakemi.banco.conta.ContaDtos.SaldoResponse;
import com.sophiaakemi.banco.conta.ContaDtos.TransacaoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/contas")
@Tag(name = "Contas", description = "Abertura, saldo, extrato, depósitos e saques")
@SecurityRequirement(name = "bearer")
public class ContaController {

    private final ContaService service;

    public ContaController(ContaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Abre uma conta para o cliente autenticado")
    public ContaResponse abrir(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody NovaContaRequest req) {
        return ContaResponse.de(service.abrir(clienteId(jwt), req.tipo()));
    }

    @GetMapping
    @Operation(summary = "Lista as contas do cliente autenticado")
    public List<ContaResponse> listar(@AuthenticationPrincipal Jwt jwt) {
        return service.listar(clienteId(jwt)).stream().map(ContaResponse::de).toList();
    }

    @GetMapping("/{numero}/saldo")
    @Operation(summary = "Consulta o saldo")
    public SaldoResponse saldo(@AuthenticationPrincipal Jwt jwt, @PathVariable String numero) {
        Conta conta = service.buscarDoCliente(clienteId(jwt), numero);
        return new SaldoResponse(conta.getNumero(), conta.getSaldo(), OffsetDateTime.now());
    }

    @GetMapping("/{numero}/extrato")
    @Operation(summary = "Consulta o extrato por período (padrão: últimos 30 dias)")
    public ExtratoResponse extrato(@AuthenticationPrincipal Jwt jwt, @PathVariable String numero,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(defaultValue = "0") int pagina,
            @RequestParam(defaultValue = "20") int tamanho) {
        return service.extrato(clienteId(jwt), numero, de, ate, pagina, tamanho);
    }

    @PostMapping("/{numero}/depositos")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Faz um depósito")
    public TransacaoResponse depositar(@AuthenticationPrincipal Jwt jwt, @PathVariable String numero,
            @Valid @RequestBody OperacaoRequest req) {
        return TransacaoResponse.de(service.depositar(clienteId(jwt), numero, req.valor(), req.descricao()));
    }

    @PostMapping("/{numero}/saques")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Faz um saque")
    public TransacaoResponse sacar(@AuthenticationPrincipal Jwt jwt, @PathVariable String numero,
            @Valid @RequestBody OperacaoRequest req) {
        return TransacaoResponse.de(service.sacar(clienteId(jwt), numero, req.valor(), req.descricao()));
    }

    static Long clienteId(Jwt jwt) {
        return Long.valueOf(jwt.getSubject());
    }
}
