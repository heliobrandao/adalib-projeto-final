package com.ada.biblioteca.service;

import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.repository.LivroRepository;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Serviço responsável pelas regras de negócio do acervo de livros da AdaLib.
 */
@Service
public class LivroService {

    private final LivroRepository livroRepository;

    public LivroService(LivroRepository livroRepository) {
        this.livroRepository = livroRepository;
    }

    public Livro cadastrarLivro(Livro livro) {
        validarLivro(livro);

        if (livroRepository.existsByIsbn(livro.getIsbn())) {
            throw new RegraNegocioException("Já existe um livro cadastrado com o ISBN " + livro.getIsbn() + ".");
        }

        return livroRepository.save(livro);
    }

    public Livro buscarPorIsbn(String isbn) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("O ISBN informado é obrigatório.");
        }
        return livroRepository.findByIsbn(isbn)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro com ISBN " + isbn + " não encontrado."));
    }

    public List<Livro> listarTodos() {
        return livroRepository.findAll();
    }

    private void validarLivro(Livro livro) {
        if (livro == null) {
            throw new IllegalArgumentException("Os dados do livro são obrigatórios.");
        }
        if (livro.getIsbn() == null || livro.getIsbn().isBlank()) {
            throw new IllegalArgumentException("O ISBN do livro é obrigatório.");
        }
        if (livro.getTitulo() == null || livro.getTitulo().isBlank()) {
            throw new IllegalArgumentException("O título do livro é obrigatório.");
        }
        if (livro.getAutor() == null || livro.getAutor().isBlank()) {
            throw new IllegalArgumentException("O autor do livro é obrigatório.");
        }
        if (livro.getCategoria() == null) {
            throw new IllegalArgumentException("A categoria do livro é obrigatória.");
        }
        if (livro.getValorReposicao() <= 0) {
            throw new IllegalArgumentException("O valor de reposição do livro deve ser maior que zero.");
        }
        if (livro.getCopiasDisponiveis() < 0) {
            throw new IllegalArgumentException("A quantidade de cópias não pode ser negativa.");
        }
    }
}
