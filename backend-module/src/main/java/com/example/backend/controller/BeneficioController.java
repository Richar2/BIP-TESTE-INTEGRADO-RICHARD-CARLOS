package com.example.backend.controller;

import com.example.backend.dto.BeneficioRequestDTO;
import com.example.backend.dto.BeneficioResponseDTO;
import com.example.backend.dto.TransferenciaRequestDTO;
import com.example.backend.dto.TransferenciaResponseDTO;
import com.example.backend.service.BeneficioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/beneficios")
@Tag(name = "Beneficios", description = "CRUD de beneficios e transferencia de valores")
public class BeneficioController {

    private final BeneficioService service;

    public BeneficioController(BeneficioService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Listar beneficios ativos")
    public ResponseEntity<List<BeneficioResponseDTO>> listar() {
        return ResponseEntity.ok(service.listarTodos());
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar beneficio por ID")
    public ResponseEntity<BeneficioResponseDTO> buscar(@PathVariable Long id) {
        return ResponseEntity.ok(service.buscarPorId(id));
    }

    @PostMapping
    @Operation(summary = "Criar novo beneficio")
    public ResponseEntity<BeneficioResponseDTO> criar(@Valid @RequestBody BeneficioRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.criar(dto));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualizar beneficio existente")
    public ResponseEntity<BeneficioResponseDTO> atualizar(@PathVariable Long id,
                                                           @Valid @RequestBody BeneficioRequestDTO dto) {
        return ResponseEntity.ok(service.atualizar(id, dto));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Desativar beneficio (exclusao logica)")
    public ResponseEntity<Void> deletar(@PathVariable Long id) {
        service.deletar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/transferencias")
    @Operation(summary = "Transferir valor entre beneficios")
    public ResponseEntity<TransferenciaResponseDTO> transferir(@Valid @RequestBody TransferenciaRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.transferir(dto));
    }
}
