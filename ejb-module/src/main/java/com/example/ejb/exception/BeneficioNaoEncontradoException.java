package com.example.ejb.exception;

public class BeneficioNaoEncontradoException extends RuntimeException {

    public BeneficioNaoEncontradoException(Long id) {
        super("Beneficio nao encontrado: " + id);
    }
}
