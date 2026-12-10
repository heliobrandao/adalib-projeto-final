package com.ada.biblioteca.controller;

import com.ada.biblioteca.controller.dto.CadastrarLivroRequest;
import com.ada.biblioteca.domain.CategoriaLivro;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.service.LivroService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LivroController.class)
class LivroControllerTest {

    private static final String URL_LIVROS = "/api/livros";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private LivroService livroService;

    @Test
    @DisplayName("POST /api/livros deve retornar 201 com header Location e o livro cadastrado")
    void deveCadastrarLivroERetornar201ComLocation() throws Exception {
        // Arrange
        CadastrarLivroRequest request = new CadastrarLivroRequest(
                "978-85-000-0001-1", "Clean Code", "Robert C. Martin", CategoriaLivro.TECNICO, 150.0, 5);
        Livro salvo = new Livro(1L, "978-85-000-0001-1", "Clean Code", "Robert C. Martin",
                CategoriaLivro.TECNICO, 150.0, 5);
        when(livroService.cadastrarLivro(any(Livro.class))).thenReturn(salvo);

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_LIVROS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/livros/978-85-000-0001-1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.isbn").value("978-85-000-0001-1"))
                .andExpect(jsonPath("$.titulo").value("Clean Code"))
                .andExpect(jsonPath("$.autor").value("Robert C. Martin"))
                .andExpect(jsonPath("$.categoria").value("TECNICO"))
                .andExpect(jsonPath("$.valorReposicao").value(150.0))
                .andExpect(jsonPath("$.copiasDisponiveis").value(5));

        ArgumentCaptor<Livro> captor = ArgumentCaptor.forClass(Livro.class);
        verify(livroService).cadastrarLivro(captor.capture());
        Livro enviado = captor.getValue();
        assertThat(enviado.getId()).isNull();
        assertThat(enviado.getIsbn()).isEqualTo("978-85-000-0001-1");
        assertThat(enviado.getTitulo()).isEqualTo("Clean Code");
        assertThat(enviado.getCategoria()).isEqualTo(CategoriaLivro.TECNICO);
        assertThat(enviado.getValorReposicao()).isEqualTo(150.0);
        assertThat(enviado.getCopiasDisponiveis()).isEqualTo(5);
    }

    @Test
    @DisplayName("POST /api/livros deve retornar 400 quando os dados do livro forem inválidos")
    void deveRetornar400QuandoDadosInvalidos() throws Exception {
        // Arrange
        CadastrarLivroRequest request = new CadastrarLivroRequest(
                "978-85-000-0001-1", "Clean Code", "Robert C. Martin", CategoriaLivro.TECNICO, 0.0, 5);
        when(livroService.cadastrarLivro(any(Livro.class)))
                .thenThrow(new IllegalArgumentException("O valor de reposição do livro deve ser maior que zero."));

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_LIVROS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("Requisição inválida"))
                .andExpect(jsonPath("$.mensagem").value("O valor de reposição do livro deve ser maior que zero."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/livros deve retornar 422 quando o ISBN já estiver cadastrado")
    void deveRetornar422QuandoIsbnDuplicado() throws Exception {
        // Arrange
        CadastrarLivroRequest request = new CadastrarLivroRequest(
                "978-85-000-0001-1", "Clean Code", "Robert C. Martin", CategoriaLivro.TECNICO, 150.0, 5);
        when(livroService.cadastrarLivro(any(Livro.class)))
                .thenThrow(new RegraNegocioException("Já existe um livro cadastrado com o ISBN 978-85-000-0001-1."));

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_LIVROS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isUnprocessableEntity())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Violação de regra de negócio"))
                .andExpect(jsonPath("$.mensagem").value("Já existe um livro cadastrado com o ISBN 978-85-000-0001-1."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("GET /api/livros deve retornar 200 com a lista de livros")
    void deveListarTodosOsLivros() throws Exception {
        // Arrange
        List<Livro> livros = List.of(
                new Livro(1L, "978-85-000-0001-1", "Clean Code", "Robert C. Martin", CategoriaLivro.TECNICO, 150.0, 5),
                new Livro(2L, "978-85-000-0002-2", "Dom Casmurro", "Machado de Assis", CategoriaLivro.COMUM, 40.0, 2)
        );
        when(livroService.listarTodos()).thenReturn(livros);

        // Act
        ResultActions resultado = mockMvc.perform(get(URL_LIVROS));

        // Assert
        resultado
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].isbn").value("978-85-000-0001-1"))
                .andExpect(jsonPath("$[0].titulo").value("Clean Code"))
                .andExpect(jsonPath("$[1].isbn").value("978-85-000-0002-2"))
                .andExpect(jsonPath("$[1].categoria").value("COMUM"));

        verify(livroService).listarTodos();
    }

    @Test
    @DisplayName("GET /api/livros/{isbn} deve retornar 200 com o livro encontrado")
    void deveBuscarLivroPorIsbn() throws Exception {
        // Arrange
        Livro livro = new Livro(1L, "978-85-000-0001-1", "Clean Code", "Robert C. Martin",
                CategoriaLivro.TECNICO, 150.0, 5);
        when(livroService.buscarPorIsbn("978-85-000-0001-1")).thenReturn(livro);

        // Act
        ResultActions resultado = mockMvc.perform(get(URL_LIVROS + "/{isbn}", "978-85-000-0001-1"));

        // Assert
        resultado
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.isbn").value("978-85-000-0001-1"))
                .andExpect(jsonPath("$.titulo").value("Clean Code"))
                .andExpect(jsonPath("$.autor").value("Robert C. Martin"))
                .andExpect(jsonPath("$.categoria").value("TECNICO"))
                .andExpect(jsonPath("$.copiasDisponiveis").value(5));

        verify(livroService).buscarPorIsbn("978-85-000-0001-1");
    }

    @Test
    @DisplayName("GET /api/livros/{isbn} deve retornar 404 quando o livro não existir")
    void deveRetornar404QuandoLivroNaoEncontrado() throws Exception {
        // Arrange
        when(livroService.buscarPorIsbn("000-INEXISTENTE"))
                .thenThrow(new RecursoNaoEncontradoException("Livro com ISBN 000-INEXISTENTE não encontrado."));

        // Act
        ResultActions resultado = mockMvc.perform(get(URL_LIVROS + "/{isbn}", "000-INEXISTENTE"));

        // Assert
        resultado
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.mensagem").value("Livro com ISBN 000-INEXISTENTE não encontrado."))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
