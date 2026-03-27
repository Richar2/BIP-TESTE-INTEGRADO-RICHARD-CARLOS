package com.example.backend.integration;

import com.example.backend.dto.BeneficioRequestDTO;
import com.example.backend.dto.TransferenciaRequestDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BeneficioIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    // ================================================================
    // CRUD
    // ================================================================

    @Nested
    class CrudBeneficio {

        @Test
        void fluxoCompleto_criarBuscarAtualizarDesativar() throws Exception {
            // Listar ativos (seed: 2)
            mockMvc.perform(get("/api/v1/beneficios"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));

            // Criar
            BeneficioRequestDTO create = new BeneficioRequestDTO("Beneficio C", "Descricao C", new BigDecimal("750.00"), true);
            String response = mockMvc.perform(post("/api/v1/beneficios")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(create)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.nome").value("Beneficio C"))
                    .andExpect(jsonPath("$.valor").value(750.00))
                    .andExpect(jsonPath("$.ativo").value(true))
                    .andReturn().getResponse().getContentAsString();

            Long newId = objectMapper.readTree(response).get("id").asLong();

            // Buscar
            mockMvc.perform(get("/api/v1/beneficios/" + newId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nome").value("Beneficio C"));

            // Atualizar
            BeneficioRequestDTO update = new BeneficioRequestDTO("Beneficio C Atualizado", "Nova Desc", new BigDecimal("800.00"), true);
            mockMvc.perform(put("/api/v1/beneficios/" + newId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(update)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.nome").value("Beneficio C Atualizado"))
                    .andExpect(jsonPath("$.version").exists());

            // Desativar (soft delete)
            mockMvc.perform(delete("/api/v1/beneficios/" + newId))
                    .andExpect(status().isNoContent());

            // Nao aparece mais na listagem
            mockMvc.perform(get("/api/v1/beneficios"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));

            // Mas busca direta retorna com ativo=false
            mockMvc.perform(get("/api/v1/beneficios/" + newId))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.ativo").value(false));
        }

        @Test
        void buscarInexistente_deveRetornar404() throws Exception {
            mockMvc.perform(get("/api/v1/beneficios/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.error").exists());
        }

        @Test
        void deletarJaInativo_deveRetornar400() throws Exception {
            mockMvc.perform(delete("/api/v1/beneficios/1"))
                    .andExpect(status().isNoContent());
            mockMvc.perform(delete("/api/v1/beneficios/1"))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void criarComValidacaoInvalida_deveRetornar400() throws Exception {
            String json = "{\"nome\":\"\",\"valor\":-5}";

            mockMvc.perform(post("/api/v1/beneficios")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors").exists());
        }
    }

    // ================================================================
    // TRANSFERENCIA
    // ================================================================

    @Nested
    class TransferenciaBeneficio {

        @Test
        void sucesso_deveAtualizarSaldosERegistrarHistorico() throws Exception {
            // Seed: A=1000, B=500
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("200.00"), "Teste integracao");

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("CONCLUIDA"))
                    .andExpect(jsonPath("$.valor").value(200.00))
                    .andExpect(jsonPath("$.origemNome").value("Beneficio A"))
                    .andExpect(jsonPath("$.destinoNome").value("Beneficio B"))
                    .andExpect(jsonPath("$.observacao").value("Teste integracao"))
                    .andExpect(jsonPath("$.dataHora").exists());

            // Saldos atualizados
            mockMvc.perform(get("/api/v1/beneficios/1"))
                    .andExpect(jsonPath("$.valor").value(800.00));
            mockMvc.perform(get("/api/v1/beneficios/2"))
                    .andExpect(jsonPath("$.valor").value(700.00));

            // Historico registrado
            mockMvc.perform(get("/api/v1/transferencias"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].status").value("CONCLUIDA"))
                    .andExpect(jsonPath("$[0].valor").value(200.00));
        }

        @Test
        void totalDoSaldo_deveZerarOrigem() throws Exception {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(2L, 1L, new BigDecimal("500.00"), null);

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isCreated());

            mockMvc.perform(get("/api/v1/beneficios/2"))
                    .andExpect(jsonPath("$.valor").value(0.00));
            mockMvc.perform(get("/api/v1/beneficios/1"))
                    .andExpect(jsonPath("$.valor").value(1500.00));
        }

        @Test
        void saldoInsuficiente_deveRetornar422ESaldosIntactos() throws Exception {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(2L, 1L, new BigDecimal("99999.00"), null);

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isUnprocessableEntity())
                    .andExpect(jsonPath("$.error").exists());

            // Saldos nao foram alterados
            mockMvc.perform(get("/api/v1/beneficios/2"))
                    .andExpect(jsonPath("$.valor").value(500.00));
            mockMvc.perform(get("/api/v1/beneficios/1"))
                    .andExpect(jsonPath("$.valor").value(1000.00));
        }

        @Test
        void mesmoId_deveRetornar400() throws Exception {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 1L, new BigDecimal("100.00"), null);

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void origemInexistente_deveRetornar404() throws Exception {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(999L, 1L, new BigDecimal("100.00"), null);

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void destinoInexistente_deveRetornar404() throws Exception {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 999L, new BigDecimal("100.00"), null);

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto)))
                    .andExpect(status().isNotFound());
        }

        @Test
        void valorZero_deveRetornar400PorValidacao() throws Exception {
            String json = "{\"origemId\":1,\"destinoId\":2,\"valor\":0}";

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void valorNegativo_deveRetornar400PorValidacao() throws Exception {
            String json = "{\"origemId\":1,\"destinoId\":2,\"valor\":-50}";

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void semCamposObrigatorios_deveRetornar400() throws Exception {
            String json = "{}";

            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(json))
                    .andExpect(status().isBadRequest());
        }

        @Test
        void transferenciasMultiplas_devemAcumularHistorico() throws Exception {
            // Primeira: A -> B (200)
            TransferenciaRequestDTO dto1 = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("200.00"), null);
            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto1)))
                    .andExpect(status().isCreated());

            // Segunda: B -> A (100)
            TransferenciaRequestDTO dto2 = new TransferenciaRequestDTO(2L, 1L, new BigDecimal("100.00"), null);
            mockMvc.perform(post("/api/v1/beneficios/transferencias")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(dto2)))
                    .andExpect(status().isCreated());

            // Saldos finais: A=900, B=600
            mockMvc.perform(get("/api/v1/beneficios/1"))
                    .andExpect(jsonPath("$.valor").value(900.00));
            mockMvc.perform(get("/api/v1/beneficios/2"))
                    .andExpect(jsonPath("$.valor").value(600.00));

            // Historico com 2 registros
            mockMvc.perform(get("/api/v1/transferencias"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2));
        }
    }

    // ================================================================
    // OPTIMISTIC LOCKING
    // ================================================================

    @Nested
    class OptimisticLocking {

        @Test
        void beneficioDeveTerCampoVersion() throws Exception {
            mockMvc.perform(get("/api/v1/beneficios/1"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").isNumber());
        }

        @Test
        void atualizacaoDeveRetornarVersion() throws Exception {
            BeneficioRequestDTO update = new BeneficioRequestDTO("Atualizado", "Desc", new BigDecimal("999.00"), true);

            mockMvc.perform(put("/api/v1/beneficios/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(update)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").isNumber());
        }
    }
}
