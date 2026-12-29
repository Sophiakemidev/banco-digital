package com.sophiaakemi.banco.comum;

import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
public class TratadorDeErros extends ResponseEntityExceptionHandler {
    @ExceptionHandler(ErroDeNegocio.class)
    ResponseEntity<ProblemDetail> erroDeNegocio(ErroDeNegocio erro) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(erro.status(), erro.getMessage());
        problema.setTitle(erro.status().getReasonPhrase());
        problema.setProperty("codigo", erro.codigo());
        return ResponseEntity.status(erro.status()).body(problema);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ProblemDetail> violacaoDeIntegridade(DataIntegrityViolationException erro) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                "A operação conflita com outra já registrada. Tente novamente.");
        problema.setTitle("Conflict");
        problema.setProperty("codigo", "CONFLITO");
        return ResponseEntity.status(HttpStatus.CONFLICT).body(problema);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException erro,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<CampoInvalido> campos = erro.getBindingResult().getFieldErrors().stream()
                .map(f -> new CampoInvalido(f.getField(), f.getDefaultMessage()))
                .toList();
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dados inválidos.");
        problema.setTitle("Bad Request");
        problema.setProperty("codigo", "DADOS_INVALIDOS");
        problema.setProperty("campos", campos);
        return ResponseEntity.badRequest().body(problema);
    }

    record CampoInvalido(String campo, String mensagem) {
    }
}
