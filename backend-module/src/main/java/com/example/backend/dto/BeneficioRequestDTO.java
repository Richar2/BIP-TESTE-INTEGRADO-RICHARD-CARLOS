package com.example.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record BeneficioRequestDTO(
    @NotBlank(message = "Nome e obrigatorio")
    @Size(max = 100, message = "Nome deve ter no maximo 100 caracteres")
    String nome,

    @Size(max = 255, message = "Descricao deve ter no maximo 255 caracteres")
    String descricao,

    @NotNull(message = "Valor e obrigatorio")
    @DecimalMin(value = "0.00", message = "Valor deve ser maior ou igual a zero")
    BigDecimal valor,

    Boolean ativo
) {}
