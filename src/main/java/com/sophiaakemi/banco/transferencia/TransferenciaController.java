package com.sophiaakemi.banco.transferencia;

import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaRequest;
import com.sophiaakemi.banco.transferencia.TransferenciaDtos.TransferenciaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/transferencias")
@Tag(name = "Transferências")
@SecurityRequirement(name = "bearer")
public class TransferenciaController {

    private final TransferenciaService service;

    public TransferenciaController(TransferenciaService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Transfere entre contas",
            description = "Responde 201 na primeira execução e 200 se a mesma Idempotency-Key for reenviada.")
    public ResponseEntity<TransferenciaResponse> transferir(@AuthenticationPrincipal Jwt jwt,
            @Parameter(required = true, description = "Identificador único da operação, gerado pelo cliente (ex.: um UUID). Reenviar a mesma chave não repete a transferência.")
            @RequestHeader(name = "Idempotency-Key", required = false) String chave,
            @Valid @RequestBody TransferenciaRequest req) {
        TransferenciaResponse resposta = service.transferir(Long.valueOf(jwt.getSubject()), chave, req);
        return ResponseEntity.status(resposta.repeticao() ? HttpStatus.OK : HttpStatus.CREATED).body(resposta);
    }
}
