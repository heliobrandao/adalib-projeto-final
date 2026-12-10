package com.ada.biblioteca.controller.dto;

import com.ada.biblioteca.domain.CategoriaLivro;

public record CadastrarLivroRequest(
        String isbn,
        String titulo,
        String autor,
        CategoriaLivro categoria,
        double valorReposicao,
        int copiasDisponiveis
) {
}
