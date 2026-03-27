package com.example.ejb;

import com.example.ejb.entity.Beneficio;
import com.example.ejb.entity.Transferencia;
import com.example.ejb.exception.BeneficioInativoException;
import com.example.ejb.exception.BeneficioNaoEncontradoException;
import com.example.ejb.exception.SaldoInsuficienteException;
import jakarta.ejb.Stateless;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.persistence.PersistenceContext;
import java.math.BigDecimal;

/**
 * Servico EJB para transferencia de valores entre beneficios.
 *
 * Garantias:
 * - Validacao completa de parametros antes de qualquer operacao
 * - Locks adquiridos em ordem deterministica (menor ID primeiro) para evitar deadlocks
 * - PESSIMISTIC_WRITE impede lost updates concorrentes
 * - @Version na entidade Beneficio fornece optimistic locking adicional
 * - Registro da transferencia na tabela TRANSFERENCIA para rastreabilidade
 * - @Stateless garante que cada chamada roda em sua propria transacao JTA;
 *   qualquer RuntimeException causa rollback automatico do container
 */
@Stateless
public class BeneficioEjbService {

    @PersistenceContext
    private EntityManager em;

    /**
     * Transfere valor de um beneficio para outro.
     *
     * @param fromId  ID do beneficio de origem
     * @param toId    ID do beneficio de destino
     * @param amount  valor a transferir (deve ser > 0)
     * @throws IllegalArgumentException         se parametros forem invalidos
     * @throws BeneficioNaoEncontradoException  se origem ou destino nao existir
     * @throws BeneficioInativoException         se origem ou destino estiver inativo
     * @throws SaldoInsuficienteException        se origem nao tiver saldo suficiente
     */
    public void transfer(Long fromId, Long toId, BigDecimal amount) {
        // --- 1. Validacao de parametros ---
        validarParametros(fromId, toId, amount);

        // --- 2. Aquisicao de locks em ordem deterministica (menor ID primeiro) ---
        Beneficio from;
        Beneficio to;

        if (fromId < toId) {
            from = buscarComLock(fromId);
            to   = buscarComLock(toId);
        } else {
            to   = buscarComLock(toId);
            from = buscarComLock(fromId);
        }

        // --- 3. Validacao de estado dos beneficios ---
        validarAtivo(from);
        validarAtivo(to);

        // --- 4. Validacao de saldo ---
        if (from.getValor().compareTo(amount) < 0) {
            registrarTransferencia(from, to, amount, "ERRO", "Saldo insuficiente");
            throw new SaldoInsuficienteException(
                "Saldo insuficiente no beneficio " + fromId
                + ". Disponivel: " + from.getValor()
                + ", Solicitado: " + amount
            );
        }

        // --- 5. Efetivacao da transferencia ---
        from.setValor(from.getValor().subtract(amount));
        to.setValor(to.getValor().add(amount));

        em.merge(from);
        em.merge(to);

        // --- 6. Registro para rastreabilidade ---
        registrarTransferencia(from, to, amount, "CONCLUIDA", null);
    }

    // ========== Metodos privados ==========

    private void validarParametros(Long fromId, Long toId, BigDecimal amount) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("IDs de origem e destino sao obrigatorios");
        }
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Origem e destino devem ser diferentes");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Valor da transferencia deve ser positivo");
        }
    }

    private Beneficio buscarComLock(Long id) {
        Beneficio b = em.find(Beneficio.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (b == null) {
            throw new BeneficioNaoEncontradoException(id);
        }
        return b;
    }

    private void validarAtivo(Beneficio b) {
        if (!b.getAtivo()) {
            throw new BeneficioInativoException(b.getId());
        }
    }

    private void registrarTransferencia(Beneficio from, Beneficio to,
                                         BigDecimal amount, String status,
                                         String observacao) {
        Transferencia t = new Transferencia(from, to, amount, status);
        if (observacao != null) {
            t.setObservacao(observacao);
        }
        em.persist(t);
    }
}
