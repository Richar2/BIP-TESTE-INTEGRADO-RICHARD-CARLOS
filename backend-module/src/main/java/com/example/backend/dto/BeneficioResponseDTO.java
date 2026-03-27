package com.example.backend.dto;

import com.example.backend.entity.Beneficio;
import java.math.BigDecimal;

public record BeneficioResponseDTO(
    Long id,
    String nome,
    String descricao,
    BigDecimal valor,
    Boolean ativo,
    Long version
) {
    public static BeneficioResponseDTO fromEntity(Beneficio entity) {
        return new BeneficioResponseDTO(
            entity.getId(),
            entity.getNome(),
            entity.getDescricao(),
            entity.getValor(),
            entity.getAtivo(),
            entity.getVersion()
        );
    }
}
