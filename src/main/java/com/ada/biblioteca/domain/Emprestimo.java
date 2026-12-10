package com.ada.biblioteca.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Entidade JPA que representa um empréstimo de livro realizado por um leitor.
 */
@Entity
@Table(name = "emprestimos")
public class Emprestimo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "livro_id", nullable = false)
    private Livro livro;

    @Column(nullable = false)
    private String emailLeitor;

    @Column(nullable = false)
    private LocalDate dataEmprestimo;

    @Column(nullable = false)
    private LocalDate dataPrevistaDevolucao;

    private LocalDate dataDevolucaoReal;

    @Column(nullable = false)
    private double valorMulta;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatusEmprestimo status;

    protected Emprestimo() {
    }

    public Emprestimo(
            Long id,
            Livro livro,
            String emailLeitor,
            LocalDate dataEmprestimo,
            LocalDate dataPrevistaDevolucao,
            StatusEmprestimo status
    ) {
        this.id = id;
        this.livro = livro;
        this.emailLeitor = emailLeitor;
        this.dataEmprestimo = dataEmprestimo;
        this.dataPrevistaDevolucao = dataPrevistaDevolucao;
        this.status = status;
        this.valorMulta = 0.0;
    }

    public void finalizarDevolucao(LocalDate dataDevolucaoReal, double valorMulta) {
        this.dataDevolucaoReal = dataDevolucaoReal;
        this.valorMulta = valorMulta;
        this.status = StatusEmprestimo.DEVOLVIDO;
    }

    public Long getId() {
        return id;
    }

    public Livro getLivro() {
        return livro;
    }

    public String getEmailLeitor() {
        return emailLeitor;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataPrevistaDevolucao() {
        return dataPrevistaDevolucao;
    }

    public LocalDate getDataDevolucaoReal() {
        return dataDevolucaoReal;
    }

    public double getValorMulta() {
        return valorMulta;
    }

    public StatusEmprestimo getStatus() {
        return status;
    }
}
