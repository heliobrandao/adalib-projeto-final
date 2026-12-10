package com.ada.biblioteca.controller;

import com.ada.biblioteca.controller.dto.CriarEmprestimoRequest;
import com.ada.biblioteca.controller.dto.DevolucaoResponse;
import com.ada.biblioteca.controller.dto.DevolverEmprestimoRequest;
import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.service.EmprestimoService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/emprestimos")
public class EmprestimoController {

    private final EmprestimoService emprestimoService;

    public EmprestimoController(EmprestimoService emprestimoService) {
        this.emprestimoService = emprestimoService;
    }

    @PostMapping
    public ResponseEntity<Emprestimo> realizarEmprestimo(@RequestBody CriarEmprestimoRequest request) {
        Emprestimo salvo = emprestimoService.realizarEmprestimo(
                request.isbn(),
                request.emailLeitor(),
                request.diasPrazo()
        );
        return ResponseEntity
                .created(URI.create("/api/emprestimos/" + salvo.getId()))
                .body(salvo);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Emprestimo> buscarPorId(@PathVariable Long id) {
        return ResponseEntity.ok(emprestimoService.buscarPorId(id));
    }

    @PatchMapping("/{id}/devolver")
    public ResponseEntity<DevolucaoResponse> registrarDevolucao(
            @PathVariable Long id,
            @RequestBody DevolverEmprestimoRequest request
    ) {
        DevolucaoResponse response = emprestimoService.registrarDevolucao(
                id,
                request.dataDevolucao(),
                request.leitorEstudante()
        );
        return ResponseEntity.ok(response);
    }
}
