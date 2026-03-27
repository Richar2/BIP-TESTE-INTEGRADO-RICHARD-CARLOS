package com.example.backend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "TRANSFERENCIA")
public class Transferencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BENEFICIO_ORIGEM_ID", nullable = false)
    private Beneficio origem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "BENEFICIO_DESTINO_ID", nullable = false)
    private Beneficio destino;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal valor;

    @Column(name = "DATA_HORA")
    private LocalDateTime dataHora;

    @Column(length = 20)
    private String status;

    @Column(length = 255)
    private String observacao;

    protected Transferencia() {}

    public Transferencia(Beneficio origem, Beneficio destino, BigDecimal valor, String status) {
        this.origem = origem;
        this.destino = destino;
        this.valor = valor;
        this.dataHora = LocalDateTime.now();
        this.status = status;
    }

    public Long getId() { return id; }

    public Beneficio getOrigem() { return origem; }

    public Beneficio getDestino() { return destino; }

    public BigDecimal getValor() { return valor; }

    public LocalDateTime getDataHora() { return dataHora; }

    public String getStatus() { return status; }

    public String getObservacao() { return observacao; }
    public void setObservacao(String observacao) { this.observacao = observacao; }
}
