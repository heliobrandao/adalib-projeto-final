package com.ada.biblioteca.controller;

import com.ada.biblioteca.controller.dto.CadastrarLivroRequest;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.service.LivroService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/livros")
public class LivroController {

    private final LivroService livroService;

    public LivroController(LivroService livroService) {
        this.livroService = livroService;
    }

    @PostMapping
    public ResponseEntity<Livro> cadastrar(@RequestBody CadastrarLivroRequest request) {
        Livro novoLivro = new Livro(
                null,
                request.isbn(),
                request.titulo(),
                request.autor(),
                request.categoria(),
                request.valorReposicao(),
                request.copiasDisponiveis()
        );
        Livro salvo = livroService.cadastrarLivro(novoLivro);
        return ResponseEntity
                .created(URI.create("/api/livros/" + salvo.getIsbn()))
                .body(salvo);
    }

    @GetMapping
    public ResponseEntity<List<Livro>> listarTodos() {
        return ResponseEntity.ok(livroService.listarTodos());
    }

    @GetMapping("/{isbn}")
    public ResponseEntity<Livro> buscarPorIsbn(@PathVariable String isbn) {
        return ResponseEntity.ok(livroService.buscarPorIsbn(isbn));
    }
}
