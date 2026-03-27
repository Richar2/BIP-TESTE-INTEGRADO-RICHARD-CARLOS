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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BeneficioServiceTest {

    @Mock
    private BeneficioRepository beneficioRepository;

    @Mock
    private TransferenciaRepository transferenciaRepository;

    @InjectMocks
    private BeneficioService service;

    private Beneficio beneficioA;
    private Beneficio beneficioB;

    @BeforeEach
    void setUp() {
        beneficioA = new Beneficio("Beneficio A", "Descricao A", new BigDecimal("1000.00"));
        beneficioA.setId(1L);
        beneficioA.setVersion(0L);

        beneficioB = new Beneficio("Beneficio B", "Descricao B", new BigDecimal("500.00"));
        beneficioB.setId(2L);
        beneficioB.setVersion(0L);
    }

    // ================================================================
    // CRUD
    // ================================================================

    @Nested
    class Listar {
        @Test
        void deveRetornarApenasAtivos() {
            when(beneficioRepository.findByAtivoTrue()).thenReturn(Arrays.asList(beneficioA, beneficioB));

            List<BeneficioResponseDTO> result = service.listarTodos();

            assertEquals(2, result.size());
            assertEquals("Beneficio A", result.get(0).nome());
            verify(beneficioRepository).findByAtivoTrue();
        }

        @Test
        void deveRetornarListaVazia() {
            when(beneficioRepository.findByAtivoTrue()).thenReturn(Collections.emptyList());

            List<BeneficioResponseDTO> result = service.listarTodos();

            assertTrue(result.isEmpty());
        }
    }

    @Nested
    class Buscar {
        @Test
        void existente_deveRetornarDTO() {
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));

            BeneficioResponseDTO result = service.buscarPorId(1L);

            assertEquals("Beneficio A", result.nome());
            assertEquals(new BigDecimal("1000.00"), result.valor());
        }

        @Test
        void inexistente_deveLancarException() {
            when(beneficioRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.buscarPorId(99L));
        }
    }

    @Nested
    class Criar {
        @Test
        void valido_deveRetornarDTOCriado() {
            BeneficioRequestDTO dto = new BeneficioRequestDTO("Novo", "Desc", new BigDecimal("200.00"), true);
            when(beneficioRepository.save(any(Beneficio.class))).thenReturn(beneficioA);

            BeneficioResponseDTO result = service.criar(dto);

            assertNotNull(result);
            verify(beneficioRepository).save(any(Beneficio.class));
        }

        @Test
        void semAtivo_deveDefaultTrue() {
            BeneficioRequestDTO dto = new BeneficioRequestDTO("Novo", "Desc", new BigDecimal("200.00"), null);
            when(beneficioRepository.save(any(Beneficio.class))).thenAnswer(i -> i.getArgument(0));

            service.criar(dto);

            ArgumentCaptor<Beneficio> captor = ArgumentCaptor.forClass(Beneficio.class);
            verify(beneficioRepository).save(captor.capture());
            assertTrue(captor.getValue().getAtivo());
        }
    }

    @Nested
    class Atualizar {
        @Test
        void existente_deveAtualizarCampos() {
            BeneficioRequestDTO dto = new BeneficioRequestDTO("Atualizado", "Nova Desc", new BigDecimal("1500.00"), true);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.save(any(Beneficio.class))).thenAnswer(i -> i.getArgument(0));

            BeneficioResponseDTO result = service.atualizar(1L, dto);

            assertEquals("Atualizado", beneficioA.getNome());
            assertEquals(new BigDecimal("1500.00"), beneficioA.getValor());
            assertNotNull(result);
        }

        @Test
        void inexistente_deveLancarException() {
            BeneficioRequestDTO dto = new BeneficioRequestDTO("X", "Y", BigDecimal.ONE, true);
            when(beneficioRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.atualizar(99L, dto));
        }
    }

    @Nested
    class Deletar {
        @Test
        void ativo_deveDesativar() {
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.save(any(Beneficio.class))).thenReturn(beneficioA);

            service.deletar(1L);

            assertFalse(beneficioA.getAtivo());
            verify(beneficioRepository).save(beneficioA);
        }

        @Test
        void jaInativo_deveLancarException() {
            beneficioA.setAtivo(false);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));

            assertThrows(IllegalArgumentException.class, () -> service.deletar(1L));
            verify(beneficioRepository, never()).save(any());
        }

        @Test
        void inexistente_deveLancarException() {
            when(beneficioRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.deletar(99L));
        }
    }

    // ================================================================
    // TRANSFERENCIA
    // ================================================================

    @Nested
    class Transferir {

        @Test
        void valida_deveTransferirESalvarRegistro() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("300.00"), "Teste");
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(2L)).thenReturn(Optional.of(beneficioB));
            when(beneficioRepository.save(any(Beneficio.class))).thenAnswer(i -> i.getArgument(0));
            when(transferenciaRepository.save(any(Transferencia.class))).thenAnswer(i -> i.getArgument(0));

            TransferenciaResponseDTO result = service.transferir(dto);

            // Saldos corretos
            assertEquals(new BigDecimal("700.00"), beneficioA.getValor());
            assertEquals(new BigDecimal("800.00"), beneficioB.getValor());

            // Registro salvo
            assertNotNull(result);
            verify(beneficioRepository, times(2)).save(any(Beneficio.class));

            // Verifica dados do registro
            ArgumentCaptor<Transferencia> captor = ArgumentCaptor.forClass(Transferencia.class);
            verify(transferenciaRepository).save(captor.capture());
            assertEquals("CONCLUIDA", captor.getValue().getStatus());
            assertEquals("Teste", captor.getValue().getObservacao());
        }

        @Test
        void totalDoSaldo_deveZerarOrigem() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("1000.00"), null);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(2L)).thenReturn(Optional.of(beneficioB));
            when(beneficioRepository.save(any(Beneficio.class))).thenAnswer(i -> i.getArgument(0));
            when(transferenciaRepository.save(any(Transferencia.class))).thenAnswer(i -> i.getArgument(0));

            service.transferir(dto);

            assertEquals(BigDecimal.ZERO.setScale(2), beneficioA.getValor());
            assertEquals(new BigDecimal("1500.00"), beneficioB.getValor());
        }

        @Test
        void saldoInsuficiente_deveLancarExceptionERegistrarErro() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("1500.00"), null);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(2L)).thenReturn(Optional.of(beneficioB));
            when(transferenciaRepository.save(any(Transferencia.class))).thenAnswer(i -> i.getArgument(0));

            assertThrows(SaldoInsuficienteException.class, () -> service.transferir(dto));

            // Saldos nao alterados
            assertEquals(new BigDecimal("1000.00"), beneficioA.getValor());
            assertEquals(new BigDecimal("500.00"), beneficioB.getValor());

            // Registro de erro salvo
            ArgumentCaptor<Transferencia> captor = ArgumentCaptor.forClass(Transferencia.class);
            verify(transferenciaRepository).save(captor.capture());
            assertEquals("ERRO", captor.getValue().getStatus());
        }

        @Test
        void mesmoId_deveLancarException() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 1L, new BigDecimal("100.00"), null);

            assertThrows(IllegalArgumentException.class, () -> service.transferir(dto));
            verifyNoInteractions(beneficioRepository);
        }

        @Test
        void origemInexistente_deveLancarException() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(99L, 2L, new BigDecimal("100.00"), null);
            when(beneficioRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.transferir(dto));
        }

        @Test
        void destinoInexistente_deveLancarException() {
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 99L, new BigDecimal("100.00"), null);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(99L)).thenReturn(Optional.empty());

            assertThrows(ResourceNotFoundException.class, () -> service.transferir(dto));
        }

        @Test
        void origemInativa_deveLancarException() {
            beneficioA.setAtivo(false);
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("100.00"), null);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(2L)).thenReturn(Optional.of(beneficioB));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.transferir(dto));
            assertTrue(ex.getMessage().contains("inativo"));
        }

        @Test
        void destinoInativo_deveLancarException() {
            beneficioB.setAtivo(false);
            TransferenciaRequestDTO dto = new TransferenciaRequestDTO(1L, 2L, new BigDecimal("100.00"), null);
            when(beneficioRepository.findById(1L)).thenReturn(Optional.of(beneficioA));
            when(beneficioRepository.findById(2L)).thenReturn(Optional.of(beneficioB));

            IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> service.transferir(dto));
            assertTrue(ex.getMessage().contains("inativo"));
        }
    }
}
