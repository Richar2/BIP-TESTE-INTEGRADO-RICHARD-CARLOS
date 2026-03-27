package com.example.backend.service;

import com.example.backend.dto.TransferenciaResponseDTO;
import com.example.backend.entity.Transferencia;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.repository.TransferenciaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TransferenciaService {

    private final TransferenciaRepository repository;

    public TransferenciaService(TransferenciaRepository repository) {
        this.repository = repository;
    }

    public List<TransferenciaResponseDTO> listarTodas() {
        return repository.findAllByOrderByDataHoraDesc().stream()
                .map(TransferenciaResponseDTO::fromEntity)
                .toList();
    }

    public TransferenciaResponseDTO buscarPorId(Long id) {
        Transferencia entity = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Transferencia nao encontrada: " + id));
        return TransferenciaResponseDTO.fromEntity(entity);
    }
}
