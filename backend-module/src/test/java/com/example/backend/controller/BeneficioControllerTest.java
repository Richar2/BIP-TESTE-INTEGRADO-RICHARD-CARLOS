package com.example.backend.controller;

import com.example.backend.dto.BeneficioRequestDTO;
import com.example.backend.dto.BeneficioResponseDTO;
import com.example.backend.dto.TransferenciaRequestDTO;
import com.example.backend.dto.TransferenciaResponseDTO;
import com.example.backend.exception.ResourceNotFoundException;
import com.example.backend.exception.SaldoInsuficienteException;
import com.example.backend.service.BeneficioService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(BeneficioController.class)
class BeneficioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BeneficioService service;

    @Autowired
    private ObjectMapper objectMapper;

    // ========== LISTAR ==========

    @Test
    void listar_deveRetornar200ComLista() throws Exception {
        BeneficioResponseDTO dto = new BeneficioResponseDTO(1L, "Beneficio A", "Desc", new BigDecimal("1000.00"), true, 0L);
        when(service.listarTodos()).thenReturn(Arrays.asList(dto));

        mockMvc.perform(get("/api/v1/beneficios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nome").value("Beneficio A"))
                .andExpect(jsonPath("$[0].id").value(1));
    }

    @Test
    void listar_vazio_deveRetornar200ComArrayVazio() throws Exception {
        when(service.listarTodos()).thenReturn(Collections.emptyList());

        mockMvc.perform(get("/api/v1/beneficios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ========== BUSCAR ==========

    @Test
    void buscar_existente_deveRetornar200() throws Exception {
        BeneficioResponseDTO dto = new BeneficioResponseDTO(1L, "Beneficio A", "Desc", new BigDecimal("1000.00"), true, 0L);
        when(service.buscarPorId(1L)).thenReturn(dto);

        mockMvc.perform(get("/api/v1/beneficios/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Beneficio A"))
                .andExpect(jsonPath("$.valor").value(1000.00));
    }

    @Test
    void buscar_inexistente_deveRetornar404ComErro() throws Exception {
        when(service.buscarPorId(99L)).thenThrow(new ResourceNotFoundException("Beneficio nao encontrado: 99"));

        mockMvc.perform(get("/api/v1/beneficios/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Beneficio nao encontrado: 99"));
    }

    // ========== CRIAR ==========

    @Test
    void criar_valido_deveRetornar201() throws Exception {
        BeneficioRequestDTO request = new BeneficioRequestDTO("Novo", "Desc", new BigDecimal("200.00"), true);
        BeneficioResponseDTO response = new BeneficioResponseDTO(3L, "Novo", "Desc", new BigDecimal("200.00"), true, 0L);
        when(service.criar(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.nome").value("Novo"));
    }

    @Test
    void criar_semNome_deveRetornar400() throws Exception {
        BeneficioRequestDTO invalid = new BeneficioRequestDTO("", "Desc", new BigDecimal("200.00"), true);

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors").exists());
    }

    @Test
    void criar_semValor_deveRetornar400() throws Exception {
        String json = "{\"nome\":\"Teste\",\"descricao\":\"Desc\",\"ativo\":true}";

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.valor").exists());
    }

    @Test
    void criar_valorNegativo_deveRetornar400() throws Exception {
        BeneficioRequestDTO invalid = new BeneficioRequestDTO("Teste", "Desc", new BigDecimal("-10.00"), true);

        mockMvc.perform(post("/api/v1/beneficios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest());
    }

    // ========== ATUALIZAR ==========

    @Test
    void atualizar_deveRetornar200() throws Exception {
        BeneficioRequestDTO request = new BeneficioRequestDTO("Atualizado", "Nova Desc", new BigDecimal("1500.00"), true);
        BeneficioResponseDTO response = new BeneficioResponseDTO(1L, "Atualizado", "Nova Desc", new BigDecimal("1500.00"), true, 1L);
        when(service.atualizar(eq(1L), any())).thenReturn(response);

        mockMvc.perform(put("/api/v1/beneficios/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Atualizado"));
    }

    // ========== DELETAR ==========

    @Test
    void deletar_deveRetornar204() throws Exception {
        doNothing().when(service).deletar(1L);

        mockMvc.perform(delete("/api/v1/beneficios/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deletar_jaInativo_deveRetornar400() throws Exception {
        doThrow(new IllegalArgumentException("Beneficio ja esta inativo: 1")).when(service).deletar(1L);

        mockMvc.perform(delete("/api/v1/beneficios/1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Beneficio ja esta inativo: 1"));
    }

    // ========== TRANSFERIR ==========

    @Test
    void transferir_valido_deveRetornar201ComDados() throws Exception {
        TransferenciaRequestDTO request = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("300.00"), null);
        TransferenciaResponseDTO response = new TransferenciaResponseDTO(
                1L, 1L, "Beneficio A", 2L, "Beneficio B",
                new BigDecimal("300.00"), LocalDateTime.now(), "CONCLUIDA", null);
        when(service.transferir(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                .andExpect(jsonPath("$.origemNome").value("Beneficio A"))
                .andExpect(jsonPath("$.destinoNome").value("Beneficio B"))
                .andExpect(jsonPath("$.valor").value(300.00));
    }

    @Test
    void transferir_saldoInsuficiente_deveRetornar422() throws Exception {
        TransferenciaRequestDTO request = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("5000.00"), null);
        doThrow(new SaldoInsuficienteException("Saldo insuficiente")).when(service).transferir(any());

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void transferir_mesmoId_deveRetornar400() throws Exception {
        TransferenciaRequestDTO request = new TransferenciaRequestDTO(1L, 1L, new BigDecimal("100.00"), null);
        doThrow(new IllegalArgumentException("Origem e destino devem ser diferentes")).when(service).transferir(any());

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Origem e destino devem ser diferentes"));
    }

    @Test
    void transferir_valorZero_deveRetornar400PorValidacao() throws Exception {
        String json = "{\"origemId\":1,\"destinoId\":2,\"valor\":0}";

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.valor").exists());
    }

    @Test
    void transferir_semValor_deveRetornar400PorValidacao() throws Exception {
        String json = "{\"origemId\":1,\"destinoId\":2}";

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.valor").exists());
    }

    @Test
    void transferir_semOrigemId_deveRetornar400PorValidacao() throws Exception {
        String json = "{\"destinoId\":2,\"valor\":100}";

        mockMvc.perform(post("/api/v1/beneficios/transferencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.origemId").exists());
    }
}
