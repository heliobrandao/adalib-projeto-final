package com.ada.biblioteca.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Entidade JPA que representa um livro cadastrado no acervo da biblioteca AdaLib.
 */
@Entity
@Table(name = "livros")
public class Livro {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String isbn;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private String autor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CategoriaLivro categoria;

    @Column(nullable = false)
    private double valorReposicao;

    @Column(nullable = false)
    private int copiasDisponiveis;

    protected Livro() {
    }

    public Livro(
            Long id,
            String isbn,
            String titulo,
            String autor,
            CategoriaLivro categoria,
            double valorReposicao,
            int copiasDisponiveis
    ) {
        this.id = id;
        this.isbn = isbn;
        this.titulo = titulo;
        this.autor = autor;
        this.categoria = categoria;
        this.valorReposicao = valorReposicao;

        // Valida se a quantidade de cópias é negativa
        if (copiasDisponiveis < 0) {
            throw new IllegalArgumentException(
                "A quantidade de cópias não pode ser negativa."
            );
        }

        this.copiasDisponiveis = copiasDisponiveis;
    }

    public void decrementarCopia() {

        // incluindo validação para não permitir decrementar se não houver cópias disponíveis
        if (this.copiasDisponiveis <= 0) {
            throw new IllegalStateException(
                "Não existem cópias disponíveis para empréstimo."
            );
        }



        this.copiasDisponiveis -= 1;
    }

    public void incrementarCopia() {
        this.copiasDisponiveis += 1;
    }

    public Long getId() {
        return id;
    }

    public String getIsbn() {
        return isbn;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getAutor() {
        return autor;
    }

    public CategoriaLivro getCategoria() {
        return categoria;
    }

    public double getValorReposicao() {
        return valorReposicao;
    }

    public int getCopiasDisponiveis() {
        return copiasDisponiveis;
    }
}
