package com.example.backend.dto;

import com.example.backend.entity.Transferencia;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransferenciaResponseDTO(
    Long id,
    Long origemId,
    String origemNome,
    Long destinoId,
    String destinoNome,
    BigDecimal valor,
    LocalDateTime dataHora,
    String status,
    String observacao
) {
    public static TransferenciaResponseDTO fromEntity(Transferencia entity) {
        return new TransferenciaResponseDTO(
            entity.getId(),
            entity.getOrigem().getId(),
            entity.getOrigem().getNome(),
            entity.getDestino().getId(),
            entity.getDestino().getNome(),
            entity.getValor(),
            entity.getDataHora(),
            entity.getStatus(),
            entity.getObservacao()
        );
    }
}
