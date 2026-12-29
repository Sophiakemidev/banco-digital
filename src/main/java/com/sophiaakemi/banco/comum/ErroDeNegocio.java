package com.sophiaakemi.banco.comum;

import org.springframework.http.HttpStatus;

public class ErroDeNegocio extends RuntimeException {
    private final HttpStatus status;
    private final String codigo;

    public ErroDeNegocio(HttpStatus status, String codigo, String mensagem) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
    }

    public HttpStatus status() {
        return status;
    }

    public String codigo() {
        return codigo;
    }

    public static ErroDeNegocio saldoInsuficiente() {
        return new ErroDeNegocio(HttpStatus.UNPROCESSABLE_CONTENT, "SALDO_INSUFICIENTE",
                "Saldo insuficiente para realizar a operação.");
    }

    public static ErroDeNegocio contaNaoEncontrada() {
        return new ErroDeNegocio(HttpStatus.NOT_FOUND, "CONTA_NAO_ENCONTRADA", "Conta não encontrada.");
    }

    public static ErroDeNegocio contaDestinoNaoEncontrada() {
        return new ErroDeNegocio(HttpStatus.NOT_FOUND, "CONTA_DESTINO_NAO_ENCONTRADA",
                "Conta de destino não encontrada.");
    }

    public static ErroDeNegocio valorInvalido(String detalhe) {
        return new ErroDeNegocio(HttpStatus.UNPROCESSABLE_CONTENT, "VALOR_INVALIDO", detalhe);
    }

    public static ErroDeNegocio mesmaConta() {
        return new ErroDeNegocio(HttpStatus.UNPROCESSABLE_CONTENT, "MESMA_CONTA",
                "A conta de origem e a de destino precisam ser diferentes.");
    }

    public static ErroDeNegocio chaveReutilizada() {
        return new ErroDeNegocio(HttpStatus.CONFLICT, "CHAVE_IDEMPOTENCIA_REUTILIZADA",
                "Esta chave de idempotência já foi usada em uma transferência com outros dados.");
    }

    public static ErroDeNegocio cadastroDuplicado(String campo) {
        return new ErroDeNegocio(HttpStatus.CONFLICT, "CADASTRO_DUPLICADO",
                "Já existe um cliente com este " + campo + ".");
    }

    public static ErroDeNegocio credenciaisInvalidas() {
        return new ErroDeNegocio(HttpStatus.UNAUTHORIZED, "CREDENCIAIS_INVALIDAS", "Email ou senha incorretos.");
    }
}
