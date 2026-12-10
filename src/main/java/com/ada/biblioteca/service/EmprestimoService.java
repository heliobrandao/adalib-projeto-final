package com.ada.biblioteca.service;

import com.ada.biblioteca.controller.dto.DevolucaoResponse;
import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.domain.StatusEmprestimo;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.repository.EmprestimoRepository;
import com.ada.biblioteca.repository.LivroRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Serviço responsável pelo fluxo de empréstimos e devoluções da biblioteca AdaLib.
 */
@Service
public class EmprestimoService {

    private static final long LIMITE_EMPRESTIMOS_ATIVOS = 3L;

    private final EmprestimoRepository emprestimoRepository;
    private final LivroRepository livroRepository;
    private final NotificacaoBibliotecaService notificacaoService;
    private final CalculadoraMultaAtrasoService calculadoraMultaService;

    public EmprestimoService(
            EmprestimoRepository emprestimoRepository,
            LivroRepository livroRepository,
            NotificacaoBibliotecaService notificacaoService,
            CalculadoraMultaAtrasoService calculadoraMultaService
    ) {
        this.emprestimoRepository = emprestimoRepository;
        this.livroRepository = livroRepository;
        this.notificacaoService = notificacaoService;
        this.calculadoraMultaService = calculadoraMultaService;
    }

    @Transactional
    public Emprestimo realizarEmprestimo(String isbn, String emailLeitor, int diasPrazo) {
        if (isbn == null || isbn.isBlank()) {
            throw new IllegalArgumentException("O ISBN do livro é obrigatório.");
        }
        if (emailLeitor == null || !emailLeitor.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido para o leitor.");
        }
        if (diasPrazo < 1) {
            throw new IllegalArgumentException("O prazo do empréstimo deve ser de pelo menos 1 dia.");
        }

        Livro livro = livroRepository.findByIsbn(isbn)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro com ISBN " + isbn + " não encontrado."));

        if (livro.getCopiasDisponiveis() <= 0) {
            throw new RegraNegocioException("Não há cópias disponíveis do livro '" + livro.getTitulo() + "'.");
        }

        long emprestimosAtivos = emprestimoRepository.countByEmailLeitorAndStatus(emailLeitor, StatusEmprestimo.ATIVO);
        if (emprestimosAtivos >= LIMITE_EMPRESTIMOS_ATIVOS) {
            throw new RegraNegocioException("O leitor já possui 3 empréstimos ativos.");
        }

        livro.decrementarCopia();
        livroRepository.save(livro);

        LocalDate hoje = LocalDate.now();
        Emprestimo novoEmprestimo = new Emprestimo(
                null,
                livro,
                emailLeitor,
                hoje,
                hoje.plusDays(diasPrazo),
                StatusEmprestimo.ATIVO
        );

        Emprestimo salvo = emprestimoRepository.save(novoEmprestimo);
        notificacaoService.notificarEmprestimo(emailLeitor, livro.getTitulo(), salvo.getDataPrevistaDevolucao());
        return salvo;
    }

    public Emprestimo buscarPorId(Long id) {
        return emprestimoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empréstimo com ID " + id + " não encontrado."));
    }

    @Transactional
    public DevolucaoResponse registrarDevolucao(Long emprestimoId, LocalDate dataDevolucao, boolean leitorEstudante) {
        if (dataDevolucao == null) {
            throw new IllegalArgumentException("A data de devolução é obrigatória.");
        }

        Emprestimo emprestimo = buscarPorId(emprestimoId);

        if (emprestimo.getStatus() == StatusEmprestimo.DEVOLVIDO) {
            throw new RegraNegocioException("O empréstimo " + emprestimoId + " já foi devolvido.");
        }
        if (dataDevolucao.isBefore(emprestimo.getDataEmprestimo())) {
            throw new IllegalArgumentException("A data de devolução não pode ser anterior à data do empréstimo.");
        }

        long diasAtraso = Math.max(0L, ChronoUnit.DAYS.between(emprestimo.getDataPrevistaDevolucao(), dataDevolucao));
        Livro livro = emprestimo.getLivro();
        double valorMulta = calculadoraMultaService.calcularMulta(
                diasAtraso,
                livro.getCategoria(),
                livro.getValorReposicao(),
                leitorEstudante
        );

        emprestimo.finalizarDevolucao(dataDevolucao, valorMulta);
        emprestimoRepository.save(emprestimo);

        livro.incrementarCopia();
        livroRepository.save(livro);

        return new DevolucaoResponse(emprestimo.getId(), StatusEmprestimo.DEVOLVIDO, diasAtraso, valorMulta);
    }
}
