package com.example.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record TransferenciaRequestDTO(
    @NotNull(message = "ID de origem e obrigatorio")
    Long origemId,

    @NotNull(message = "ID de destino e obrigatorio")
    Long destinoId,

    @NotNull(message = "Valor e obrigatorio")
    @DecimalMin(value = "0.01", message = "Valor deve ser maior que zero")
    BigDecimal valor,

    @Size(max = 255, message = "Observacao deve ter no maximo 255 caracteres")
    String observacao
) {}
