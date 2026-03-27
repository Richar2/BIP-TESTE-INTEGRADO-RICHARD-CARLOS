package com.example.backend.service;

import com.example.backend.dto.BeneficioRequestDTO;
import com.example.backend.dto.BeneficioResponseDTO;
import com.example.backend.dto.TransferenciaRequestDTO;
import com.example.backend.dto.TransferenciaResponseDTO;
import com.example.backend.entity.Beneficio;
import com.example.backend.entity.Transferencia;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.exception.SaldoInsuficienteException;
import com.example.backend.repository.BeneficioRepository;
import com.example.backend.repository.TransferenciaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BeneficioService {

    private final BeneficioRepository beneficioRepository;
    private final TransferenciaRepository transferenciaRepository;

    public BeneficioService(BeneficioRepository beneficioRepository,
                            TransferenciaRepository transferenciaRepository) {
        this.beneficioRepository = beneficioRepository;
        this.transferenciaRepository = transferenciaRepository;
    }

    public List<BeneficioResponseDTO> listarTodos() {
        return beneficioRepository.findByAtivoTrue().stream()
                .map(BeneficioResponseDTO::fromEntity)
                .toList();
    }

    public BeneficioResponseDTO buscarPorId(Long id) {
        return BeneficioResponseDTO.fromEntity(findOrThrow(id));
    }

    @Transactional
    public BeneficioResponseDTO criar(BeneficioRequestDTO dto) {
        Beneficio entity = new Beneficio();
        entity.setNome(dto.nome());
        entity.setDescricao(dto.descricao());
        entity.setValor(dto.valor());
        entity.setAtivo(dto.ativo() != null ? dto.ativo() : true);
        return BeneficioResponseDTO.fromEntity(beneficioRepository.save(entity));
    }

    @Transactional
    public BeneficioResponseDTO atualizar(Long id, BeneficioRequestDTO dto) {
        Beneficio entity = findOrThrow(id);
        entity.setNome(dto.nome());
        entity.setDescricao(dto.descricao());
        entity.setValor(dto.valor());
        if (dto.ativo() != null) {
            entity.setAtivo(dto.ativo());
        }
        return BeneficioResponseDTO.fromEntity(beneficioRepository.save(entity));
    }

    @Transactional
    public void deletar(Long id) {
        Beneficio entity = findOrThrow(id);
        if (!entity.getAtivo()) {
            throw new IllegalArgumentException("Beneficio ja esta inativo: " + id);
        }
        entity.setAtivo(false);
        beneficioRepository.save(entity);
    }

    /**
     * Transferencia de valor entre beneficios.
     * Integra a logica corrigida do BeneficioEjbService no contexto Spring:
     * - Validacao de IDs distintos
     * - Validacao de existencia e estado ativo
     * - Validacao de saldo suficiente
     * - Registro na tabela TRANSFERENCIA
     * - @Transactional garante atomicidade
     * - @Version na entidade garante optimistic locking
     */
    @Transactional
    public TransferenciaResponseDTO transferir(TransferenciaRequestDTO dto) {
        if (dto.origemId().equals(dto.destinoId())) {
            throw new IllegalArgumentException("Origem e destino devem ser diferentes");
        }

        Beneficio origem = findOrThrow(dto.origemId());
        Beneficio destino = findOrThrow(dto.destinoId());

        if (!origem.getAtivo()) {
            throw new IllegalArgumentException("Beneficio de origem esta inativo: " + dto.origemId());
        }
        if (!destino.getAtivo()) {
            throw new IllegalArgumentException("Beneficio de destino esta inativo: " + dto.destinoId());
        }

        if (origem.getValor().compareTo(dto.valor()) < 0) {
            Transferencia erro = new Transferencia(origem, destino, dto.valor(), "ERRO");
            erro.setObservacao("Saldo insuficiente");
            transferenciaRepository.save(erro);

            throw new SaldoInsuficienteException(
                "Saldo insuficiente no beneficio " + dto.origemId()
                + ". Disponivel: " + origem.getValor()
                + ", Solicitado: " + dto.valor()
            );
        }

        origem.setValor(origem.getValor().subtract(dto.valor()));
        destino.setValor(destino.getValor().add(dto.valor()));

        beneficioRepository.save(origem);
        beneficioRepository.save(destino);

        Transferencia transferencia = new Transferencia(origem, destino, dto.valor(), "CONCLUIDA");
        if (dto.observacao() != null) {
            transferencia.setObservacao(dto.observacao());
        }
        transferenciaRepository.save(transferencia);

        return TransferenciaResponseDTO.fromEntity(transferencia);
    }

    private Beneficio findOrThrow(Long id) {
        return beneficioRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Beneficio nao encontrado: " + id));
    }
}
