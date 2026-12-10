package com.ada.biblioteca.service;

import com.ada.biblioteca.domain.CategoriaLivro;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@ExtendWith(MockitoExtension.class)
class LivroServiceTest {

    @Mock
    private LivroRepository livroRepository;

    @InjectMocks
    private LivroService livroService;

    private Livro livro;

    @BeforeEach
    void prepararDados() {
        livro = new Livro(
                null,
                "978-85-01-12345-6",
                "Introdução a Java",
                "Ada Lovelace",
                CategoriaLivro.TECNICO,
                120.0,
                3
        );
    }

    @Test
    @DisplayName("Deve cadastrar um livro quando o ISBN ainda não existe")
    void deveCadastrarLivroQuandoIsbnNaoExiste() {
        // Arrange
        when(livroRepository.existsByIsbn(livro.getIsbn())).thenReturn(false);
        when(livroRepository.save(livro)).thenReturn(livro);

        // Act
        Livro livroCadastrado = livroService.cadastrarLivro(livro);

        // Assert
        assertSame(livro, livroCadastrado);

        ArgumentCaptor<Livro> livroCaptor = ArgumentCaptor.forClass(Livro.class);
        verify(livroRepository, times(1)).existsByIsbn(livro.getIsbn());
        verify(livroRepository, times(1)).save(livroCaptor.capture());

        Livro livroSalvo = livroCaptor.getValue();
        assertEquals(livro.getIsbn(), livroSalvo.getIsbn());
        assertEquals(livro.getTitulo(), livroSalvo.getTitulo());
        assertEquals(livro.getAutor(), livroSalvo.getAutor());
        assertEquals(livro.getCategoria(), livroSalvo.getCategoria());
    }

    @Test
    @DisplayName("Deve lançar uma exceção ao cadastrar livro com ISBN já existente")
    void deveLancarExcecaoAoCadastrarLivroComIsbnExistente() {
        // Arrange
        when(livroRepository.existsByIsbn(livro.getIsbn())).thenReturn(true);

        // Act & Assert
        assertThrows(RegraNegocioException.class, () -> livroService.cadastrarLivro(livro));
        verify(livroRepository, times(1)).existsByIsbn(livro.getIsbn());
        verify(livroRepository, never()).save(any());
    }

    @Test
    @DisplayName("Deve buscar um livro pelo ISBN existente")
    void deveBuscarLivroPorIsbnExistente() {
        // Arrange
        when(livroRepository.findByIsbn(livro.getIsbn())).thenReturn(Optional.of(livro));

        // Act
        Livro livroEncontrado = livroService.buscarPorIsbn(livro.getIsbn());

        // Assert
        assertSame(livro, livroEncontrado);
        verify(livroRepository, times(1)).findByIsbn(livro.getIsbn());
    }

    @Test
    @DisplayName("Deve lançar exceção ao buscar ISBN inexistente")
    void deveLancarExcecaoAoBuscarIsbnInexistente() {
        // Arrange
        String isbn = "978-inexistente";
        when(livroRepository.findByIsbn(isbn)).thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
                RecursoNaoEncontradoException.class,
                () -> livroService.buscarPorIsbn(isbn)
        );
        verify(livroRepository, times(1)).findByIsbn(isbn);
    }

    @Test
    @DisplayName("Deve rejeitar consulta com ISBN em branco")
    void deveRejeitarConsultaComIsbnEmBranco() {
        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> livroService.buscarPorIsbn("   ")
        );

        verify(livroRepository, never()).findByIsbn(any());
    }

    @Test
    @DisplayName("Deve listar todos os livros cadastrados")
    void deveListarTodosOsLivros() {
        // Arrange
        when(livroRepository.findAll()).thenReturn(List.of(livro));

        // Act
        List<Livro> livros = livroService.listarTodos();

        // Assert
        assertEquals(1, livros.size());
        assertSame(livro, livros.get(0));
        verify(livroRepository, times(1)).findAll();
    }

    @ParameterizedTest
    @CsvSource({
        "978-85-01-88888-8, , Autor, TECNICO, 120.0, 3",
        "978-85-01-77777-7, Livro Inválido, , TECNICO, 120.0, 3",
        "978-85-01-66666-6, Livro Inválido, Autor, , 120.0, 3",
        "978-85-01-55555-5, Livro Inválido, Autor, TECNICO, -50.0, 3"
    })
    @DisplayName("Deve rejeitar cadastro de livro com dados inválidos")
    void deveRejeitarCadastroDeLivroComDadosInvalidos(String isbn, String titulo, String autor, String categoria, Double preco, Integer copias) {
        // Arrange
        Livro livroInvalido = new Livro(null, isbn, titulo, autor, categoria == null ? null : CategoriaLivro.valueOf(categoria), preco, copias);

        // Act & Assert
        assertThrows(IllegalArgumentException.class, () -> livroService.cadastrarLivro(livroInvalido));

        verify(livroRepository, never()).existsByIsbn(any());
        verify(livroRepository, never()).save(any(Livro.class));
    }

    @ParameterizedTest(name = "valor={0}, copias={1} deve ser inválido")
    @CsvSource({
            "0.0, 1",
            "-10.0, 1"
    })
    @DisplayName("Deve rejeitar valores inválidos de reposição ou cópias")
    void deveRejeitarValoresInvalidos(double valorReposicao, int copiasDisponiveis) {
        // Arrange
        Livro livroInvalido = new Livro(
                null,
                "978-85-01-99999-1",
                "Livro inválido",
                "Autor",
                CategoriaLivro.COMUM,
                valorReposicao,
                copiasDisponiveis
        );

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> livroService.cadastrarLivro(livroInvalido)
        );

        verify(livroRepository, never()).existsByIsbn(any());
        verify(livroRepository, never()).save(any(Livro.class));
    }
}
