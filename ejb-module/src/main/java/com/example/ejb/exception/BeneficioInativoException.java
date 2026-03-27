package com.example.ejb.exception;

public class BeneficioInativoException extends RuntimeException {

    public BeneficioInativoException(Long id) {
        super("Beneficio esta inativo: " + id);
    }
}
