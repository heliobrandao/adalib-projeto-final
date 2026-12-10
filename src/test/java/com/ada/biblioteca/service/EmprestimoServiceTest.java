package com.ada.biblioteca.service;

import com.ada.biblioteca.controller.dto.DevolucaoResponse;
import com.ada.biblioteca.domain.CategoriaLivro;
import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.domain.StatusEmprestimo;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.repository.EmprestimoRepository;
import com.ada.biblioteca.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmprestimoServiceTest {

    @Mock
    private EmprestimoRepository emprestimoRepository;

    @Mock
    private LivroRepository livroRepository;

    @Mock
    private NotificacaoBibliotecaService notificacaoService;

    @Mock
    private CalculadoraMultaAtrasoService calculadoraMultaService;

    @InjectMocks
    private EmprestimoService emprestimoService;

    private Livro livro;

    @BeforeEach
    void prepararDados() {
        livro = new Livro(
                1L,
                "978-85-01-12345-6",
                "Introdução a Java",
                "Ada Lovelace",
                CategoriaLivro.TECNICO,
                120.0,
                3
        );
    }

    @Test
    @DisplayName("Deve realizar empréstimo quando há cópia e o leitor tem menos de três ativos")
    void deveRealizarEmprestimoValido() {
        // Arrange
        String isbn = livro.getIsbn();
        String email = "leitor@email.com";

        when(livroRepository.findByIsbn(isbn)).thenReturn(Optional.of(livro));
        when(emprestimoRepository.countByEmailLeitorAndStatus(
                email,
                StatusEmprestimo.ATIVO
        )).thenReturn(2L);
        when(livroRepository.save(livro)).thenReturn(livro);
        when(emprestimoRepository.save(org.mockito.ArgumentMatchers.any(Emprestimo.class)))
                .thenAnswer(invocacao -> {
                    Emprestimo emprestimo = invocacao.getArgument(0);

                    Emprestimo salvo = new Emprestimo(
                            10L,
                            emprestimo.getLivro(),
                            emprestimo.getEmailLeitor(),
                            emprestimo.getDataEmprestimo(),
                            emprestimo.getDataPrevistaDevolucao(),
                            emprestimo.getStatus()
                    );
                    return salvo;
                });

        // Act
        Emprestimo emprestimo = emprestimoService.realizarEmprestimo(isbn, email, 7);

        // Assert
        assertNotNull(emprestimo);
        assertEquals(10L, emprestimo.getId());
        assertEquals(email, emprestimo.getEmailLeitor());
        assertEquals(StatusEmprestimo.ATIVO, emprestimo.getStatus());
        assertEquals(2, livro.getCopiasDisponiveis());

        verify(livroRepository, times(1)).findByIsbn(isbn);
        verify(emprestimoRepository, times(1)).countByEmailLeitorAndStatus(
                email,
                StatusEmprestimo.ATIVO
        );
        verify(livroRepository, times(1)).save(livro);
        verify(emprestimoRepository, times(1)).save(org.mockito.ArgumentMatchers.any(Emprestimo.class));
        verify(notificacaoService, times(1)).notificarEmprestimo(
                org.mockito.ArgumentMatchers.eq(email),
                org.mockito.ArgumentMatchers.eq(livro.getTitulo()),
                org.mockito.ArgumentMatchers.any(LocalDate.class)
        );
    }

    @Test
    @DisplayName("Deve lançar exceção quando não há cópia disponível")
    void deveLancarExcecaoQuandoNaoHaCopiaDisponivel() {
        // Arrange
        String isbn = livro.getIsbn();
        String email = "leitor@email.com";

        livro = new Livro(
                livro.getId(),
                livro.getIsbn(),
                livro.getTitulo(),
                livro.getAutor(),
                livro.getCategoria(),
                livro.getValorReposicao(),
                0
        );

        when(livroRepository.findByIsbn(isbn)).thenReturn(Optional.of(livro));

        // Act & Assert
        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> {
            emprestimoService.realizarEmprestimo(isbn, email, 7);
        });

        assertEquals("Não há cópias disponíveis do livro '" + livro.getTitulo() + "'.", exception.getMessage());

        verify(livroRepository, times(1)).findByIsbn(isbn);
        verify(emprestimoRepository, never()).countByEmailLeitorAndStatus(anyString(), any());
        verify(livroRepository, never()).save(any(Livro.class));
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(notificacaoService, never()).notificarEmprestimo(anyString(), anyString(), any(LocalDate.class));
    }

    @Test
    @DisplayName("Deve lançar exceção quando o leitor já possui três empréstimos ativos")
    void deveLancarExcecaoQuandoLeitorJaPossuiTresEmprestimosAtivos() {
        // Arrange
        String isbn = livro.getIsbn();
        String email = "leitor@email.com";

        when(livroRepository.findByIsbn(isbn)).thenReturn(Optional.of(livro));
        when(emprestimoRepository.countByEmailLeitorAndStatus(
                email,
                StatusEmprestimo.ATIVO
        )).thenReturn(3L);

        // Act & Assert
        RegraNegocioException exception = assertThrows(RegraNegocioException.class, () -> {
            emprestimoService.realizarEmprestimo(isbn, email, 7);
        });

        assertEquals("O leitor já possui 3 empréstimos ativos.", exception.getMessage());

        verify(livroRepository, times(1)).findByIsbn(isbn);
        verify(emprestimoRepository, times(1)).countByEmailLeitorAndStatus(
                email,
                StatusEmprestimo.ATIVO
        );
        verify(livroRepository, never()).save(any(Livro.class));
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(notificacaoService, never()).notificarEmprestimo(anyString(), anyString(), any(LocalDate.class));
    }

    @Test
    @DisplayName("Não deve emprestar livro sem cópias disponíveis")
    void naoDeveEmprestarLivroSemCopia() {
        // Arrange
        Livro livroSemCopia = new Livro(
                1L,
                livro.getIsbn(),
                livro.getTitulo(),
                livro.getAutor(),
                livro.getCategoria(),
                livro.getValorReposicao(),
                0
        );

        when(livroRepository.findByIsbn(livroSemCopia.getIsbn()))
                .thenReturn(Optional.of(livroSemCopia));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> emprestimoService.realizarEmprestimo(
                        livroSemCopia.getIsbn(),
                        "leitor@email.com",
                        7
                )
        );

        verify(emprestimoRepository, never()).countByEmailLeitorAndStatus(
                anyString(),
                org.mockito.ArgumentMatchers.eq(StatusEmprestimo.ATIVO)
        );
        verify(livroRepository, never()).save(any(Livro.class));
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(notificacaoService, never()).notificarEmprestimo(
                anyString(),
                anyString(),
                org.mockito.ArgumentMatchers.any(LocalDate.class)
        );
    }

    @Test
    @DisplayName("Não deve emprestar quando o leitor já possui três empréstimos ativos")
    void naoDeveEmprestarQuandoLimiteAtivoFoiAtingido() {
        // Arrange
        String isbn = livro.getIsbn();
        String email = "leitor@email.com";

        when(livroRepository.findByIsbn(isbn)).thenReturn(Optional.of(livro));
        when(emprestimoRepository.countByEmailLeitorAndStatus(
                email,
                StatusEmprestimo.ATIVO
        )).thenReturn(3L);

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> emprestimoService.realizarEmprestimo(isbn, email, 7)
        );

        verify(livroRepository, never()).save(any(Livro.class));
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(notificacaoService, never()).notificarEmprestimo(
                anyString(),
                anyString(),
                org.mockito.ArgumentMatchers.any(LocalDate.class)
        );
    }

    @Test
    @DisplayName("Deve registrar devolução e restaurar uma cópia")
    void deveRegistrarDevolucaoERestaurarCopia() {
        // Arrange
        LocalDate dataEmprestimo = LocalDate.of(2026, 12, 1);
        LocalDate dataPrevista = LocalDate.of(2026, 12, 5);
        LocalDate dataDevolucao = LocalDate.of(2026, 12, 8);

        livro = new Livro(
                1L,
                "978-85-01-12345-6",
                "Introdução a Java",
                "Ada Lovelace",
                CategoriaLivro.TECNICO,
                120.0,
                2
        );

        Emprestimo emprestimo = new Emprestimo(
                10L,
                livro,
                "leitor@email.com",
                dataEmprestimo,
                dataPrevista,
                StatusEmprestimo.ATIVO
        );

        when(emprestimoRepository.findById(10L)).thenReturn(Optional.of(emprestimo));
        when(calculadoraMultaService.calcularMulta(
                3L,
                CategoriaLivro.TECNICO,
                120.0,
                true
        )).thenReturn(12.0);
        when(emprestimoRepository.save(emprestimo)).thenReturn(emprestimo);

        // Act
        DevolucaoResponse resposta = emprestimoService.registrarDevolucao(
                10L,
                dataDevolucao,
                true
        );

        // Assert
        assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimo.getStatus());
        assertEquals(12.0, emprestimo.getValorMulta());
        assertEquals(3, livro.getCopiasDisponiveis());
        assertEquals(10L, resposta.emprestimoId());
        assertEquals(3L, resposta.diasAtraso());
        assertEquals(12.0, resposta.valorMulta());

        verify(calculadoraMultaService, times(1)).calcularMulta(
                3L,
                CategoriaLivro.TECNICO,
                120.0,
                true
        );
        verify(emprestimoRepository, times(1)).save(emprestimo);
        verify(livroRepository, times(1)).save(livro);
    }

    @Test
    @DisplayName("Deve rejeitar devolução com data nula")
    void deveRejeitarDevolucaoComDataNula() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> emprestimoService.registrarDevolucao(10L, null, false)
        );

        verify(emprestimoRepository, never()).findById(any());
        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(calculadoraMultaService, never()).calcularMulta(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyDouble(),
                org.mockito.ArgumentMatchers.anyBoolean()
        );
    }

    @Test
    @DisplayName("Deve rejeitar devolução de empréstimo inexistente")
    void deveRejeitarDevolucaoDeEmprestimoInexistente() {
        // Arrange
        when(emprestimoRepository.findById(99L)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> emprestimoService.registrarDevolucao(
                        99L,
                        LocalDate.of(2026, 12, 8),
                        false
                )
        );

        verify(emprestimoRepository, times(1)).findById(99L);
        verify(calculadoraMultaService, never()).calcularMulta(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyDouble(),
                org.mockito.ArgumentMatchers.anyBoolean()
        );
    }

    @Test
    @DisplayName("Deve rejeitar devolução de empréstimo já devolvido")
    void deveRejeitarEmprestimoJaDevolvido() {
        // Arrange
        Emprestimo emprestimo = new Emprestimo(
                10L,
                livro,
                "leitor@email.com",
                LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 5),
                StatusEmprestimo.DEVOLVIDO
        );

        when(emprestimoRepository.findById(10L)).thenReturn(Optional.of(emprestimo));

        // Act & Assert
        assertThrows(
                RegraNegocioException.class,
                () -> emprestimoService.registrarDevolucao(
                        10L,
                        LocalDate.of(2026, 12, 8),
                        false
                )
        );

        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(livroRepository, never()).save(any(Livro.class));
        verify(calculadoraMultaService, never()).calcularMulta(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyDouble(),
                org.mockito.ArgumentMatchers.anyBoolean()
        );
    }

    @Test
    @DisplayName("Deve rejeitar devolução anterior à data do empréstimo")
    void deveRejeitarDevolucaoAnteriorAoEmprestimo() {
        // Arrange
        Emprestimo emprestimo = new Emprestimo(
                10L,
                livro,
                "leitor@email.com",
                LocalDate.of(2026, 12, 5),
                LocalDate.of(2026, 12, 10),
                StatusEmprestimo.ATIVO
        );

        when(emprestimoRepository.findById(10L)).thenReturn(Optional.of(emprestimo));

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> emprestimoService.registrarDevolucao(
                        10L,
                        LocalDate.of(2026, 12, 4),
                        false
                )
        );

        verify(emprestimoRepository, never()).save(any(Emprestimo.class));
        verify(livroRepository, never()).save(any(Livro.class));
        verify(calculadoraMultaService, never()).calcularMulta(
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyDouble(),
                org.mockito.ArgumentMatchers.anyBoolean()
        );
    }
}
