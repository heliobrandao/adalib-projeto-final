package com.ada.biblioteca.controller;

import com.ada.biblioteca.controller.dto.CriarEmprestimoRequest;
import com.ada.biblioteca.controller.dto.DevolucaoResponse;
import com.ada.biblioteca.controller.dto.DevolverEmprestimoRequest;
import com.ada.biblioteca.domain.CategoriaLivro;
import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.domain.Livro;
import com.ada.biblioteca.domain.StatusEmprestimo;
import com.ada.biblioteca.exception.RecursoNaoEncontradoException;
import com.ada.biblioteca.exception.RegraNegocioException;
import com.ada.biblioteca.service.EmprestimoService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EmprestimoController.class)
class EmprestimoControllerTest {

    private static final String URL_EMPRESTIMOS = "/api/emprestimos";
    private static final String ISBN = "978-85-000-0001-1";
    private static final String EMAIL_LEITOR = "leitor@ada.com";
    private static final LocalDate DATA_EMPRESTIMO = LocalDate.of(2026, 12, 1);
    private static final LocalDate DATA_PREVISTA = LocalDate.of(2026, 12, 8);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private EmprestimoService emprestimoService;

    private Emprestimo criarEmprestimoAtivo() {
        Livro livro = new Livro(1L, ISBN, "Clean Code", "Robert C. Martin", CategoriaLivro.TECNICO, 150.0, 4);
        return new Emprestimo(10L, livro, EMAIL_LEITOR, DATA_EMPRESTIMO, DATA_PREVISTA, StatusEmprestimo.ATIVO);
    }

    @Test
    @DisplayName("POST /api/emprestimos deve retornar 201 com header Location e o empréstimo criado")
    void deveRealizarEmprestimoERetornar201ComLocation() throws Exception {
        // Arrange
        CriarEmprestimoRequest request = new CriarEmprestimoRequest(ISBN, EMAIL_LEITOR, 7);
        when(emprestimoService.realizarEmprestimo(ISBN, EMAIL_LEITOR, 7)).thenReturn(criarEmprestimoAtivo());

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_EMPRESTIMOS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/emprestimos/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.emailLeitor").value(EMAIL_LEITOR))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataEmprestimo").value("2026-12-01"))
                .andExpect(jsonPath("$.dataPrevistaDevolucao").value("2026-12-08"))
                .andExpect(jsonPath("$.livro.isbn").value(ISBN))
                .andExpect(jsonPath("$.livro.titulo").value("Clean Code"));

        verify(emprestimoService).realizarEmprestimo(ISBN, EMAIL_LEITOR, 7);
    }

    @Test
    @DisplayName("POST /api/emprestimos deve retornar 400 quando o e-mail do leitor for inválido")
    void deveRetornar400QuandoDadosDoEmprestimoInvalidos() throws Exception {
        // Arrange
        CriarEmprestimoRequest request = new CriarEmprestimoRequest(ISBN, "email-invalido", 7);
        when(emprestimoService.realizarEmprestimo(anyString(), anyString(), anyInt()))
                .thenThrow(new IllegalArgumentException("Informe um e-mail válido para o leitor."));

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_EMPRESTIMOS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isBadRequest())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("Requisição inválida"))
                .andExpect(jsonPath("$.mensagem").value("Informe um e-mail válido para o leitor."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/emprestimos deve retornar 404 quando o livro não existir")
    void deveRetornar404QuandoLivroDoEmprestimoNaoExistir() throws Exception {
        // Arrange
        CriarEmprestimoRequest request = new CriarEmprestimoRequest("000-INEXISTENTE", EMAIL_LEITOR, 7);
        when(emprestimoService.realizarEmprestimo(anyString(), anyString(), anyInt()))
                .thenThrow(new RecursoNaoEncontradoException("Livro com ISBN 000-INEXISTENTE não encontrado."));

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_EMPRESTIMOS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isNotFound())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.mensagem").value("Livro com ISBN 000-INEXISTENTE não encontrado."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/emprestimos deve retornar 422 quando não houver cópias disponíveis")
    void deveRetornar422QuandoViolarRegraDeNegocioNoEmprestimo() throws Exception {
        // Arrange
        CriarEmprestimoRequest request = new CriarEmprestimoRequest(ISBN, EMAIL_LEITOR, 7);
        when(emprestimoService.realizarEmprestimo(anyString(), anyString(), anyInt()))
                .thenThrow(new RegraNegocioException("Não há cópias disponíveis do livro 'Clean Code'."));

        // Act
        ResultActions resultado = mockMvc.perform(post(URL_EMPRESTIMOS)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isUnprocessableEntity())
                .andExpect(header().doesNotExist("Location"))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Violação de regra de negócio"))
                .andExpect(jsonPath("$.mensagem").value("Não há cópias disponíveis do livro 'Clean Code'."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("GET /api/emprestimos/{id} deve retornar 200 com o empréstimo encontrado")
    void deveBuscarEmprestimoPorId() throws Exception {
        // Arrange
        when(emprestimoService.buscarPorId(10L)).thenReturn(criarEmprestimoAtivo());

        // Act
        ResultActions resultado = mockMvc.perform(get(URL_EMPRESTIMOS + "/{id}", 10L));

        // Assert
        resultado
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.emailLeitor").value(EMAIL_LEITOR))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.dataPrevistaDevolucao").value("2026-12-08"))
                .andExpect(jsonPath("$.livro.isbn").value(ISBN));

        verify(emprestimoService).buscarPorId(10L);
    }

    @Test
    @DisplayName("GET /api/emprestimos/{id} deve retornar 404 quando o empréstimo não existir")
    void deveRetornar404QuandoEmprestimoNaoEncontrado() throws Exception {
        // Arrange
        when(emprestimoService.buscarPorId(99L))
                .thenThrow(new RecursoNaoEncontradoException("Empréstimo com ID 99 não encontrado."));

        // Act
        ResultActions resultado = mockMvc.perform(get(URL_EMPRESTIMOS + "/{id}", 99L));

        // Assert
        resultado
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.mensagem").value("Empréstimo com ID 99 não encontrado."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("PATCH /api/emprestimos/{id}/devolver deve retornar 200 com o resumo da devolução")
    void deveRegistrarDevolucaoERetornar200() throws Exception {
        // Arrange
        LocalDate dataDevolucao = LocalDate.of(2026, 12, 10);
        DevolverEmprestimoRequest request = new DevolverEmprestimoRequest(dataDevolucao, true);
        DevolucaoResponse response = new DevolucaoResponse(10L, StatusEmprestimo.DEVOLVIDO, 2L, 7.5);
        when(emprestimoService.registrarDevolucao(10L, dataDevolucao, true)).thenReturn(response);

        // Act
        ResultActions resultado = mockMvc.perform(patch(URL_EMPRESTIMOS + "/{id}/devolver", 10L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emprestimoId").value(10))
                .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
                .andExpect(jsonPath("$.diasAtraso").value(2))
                .andExpect(jsonPath("$.valorMulta").value(7.5));

        verify(emprestimoService).registrarDevolucao(10L, dataDevolucao, true);
    }

    @Test
    @DisplayName("PATCH /api/emprestimos/{id}/devolver deve retornar 400 quando a data de devolução for anterior ao empréstimo")
    void deveRetornar400QuandoDataDeDevolucaoInvalida() throws Exception {
        // Arrange
        LocalDate dataAnterior = LocalDate.of(2026, 11, 30);
        DevolverEmprestimoRequest request = new DevolverEmprestimoRequest(dataAnterior, false);
        when(emprestimoService.registrarDevolucao(eq(10L), eq(dataAnterior), anyBoolean()))
                .thenThrow(new IllegalArgumentException(
                        "A data de devolução não pode ser anterior à data do empréstimo."));

        // Act
        ResultActions resultado = mockMvc.perform(patch(URL_EMPRESTIMOS + "/{id}/devolver", 10L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erro").value("Requisição inválida"))
                .andExpect(jsonPath("$.mensagem").value(
                        "A data de devolução não pode ser anterior à data do empréstimo."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("PATCH /api/emprestimos/{id}/devolver deve retornar 404 quando o empréstimo não existir")
    void deveRetornar404AoDevolverEmprestimoInexistente() throws Exception {
        // Arrange
        DevolverEmprestimoRequest request = new DevolverEmprestimoRequest(LocalDate.of(2026, 12, 10), false);
        when(emprestimoService.registrarDevolucao(eq(99L), eq(LocalDate.of(2026, 12, 10)), anyBoolean()))
                .thenThrow(new RecursoNaoEncontradoException("Empréstimo com ID 99 não encontrado."));

        // Act
        ResultActions resultado = mockMvc.perform(patch(URL_EMPRESTIMOS + "/{id}/devolver", 99L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.erro").value("Recurso não encontrado"))
                .andExpect(jsonPath("$.mensagem").value("Empréstimo com ID 99 não encontrado."))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("PATCH /api/emprestimos/{id}/devolver deve retornar 422 quando o empréstimo já tiver sido devolvido")
    void deveRetornar422QuandoEmprestimoJaDevolvido() throws Exception {
        // Arrange
        DevolverEmprestimoRequest request = new DevolverEmprestimoRequest(LocalDate.of(2026, 12, 10), false);
        when(emprestimoService.registrarDevolucao(anyLong(), eq(LocalDate.of(2026, 12, 10)), anyBoolean()))
                .thenThrow(new RegraNegocioException("O empréstimo 10 já foi devolvido."));

        // Act
        ResultActions resultado = mockMvc.perform(patch(URL_EMPRESTIMOS + "/{id}/devolver", 10L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // Assert
        resultado
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.erro").value("Violação de regra de negócio"))
                .andExpect(jsonPath("$.mensagem").value("O empréstimo 10 já foi devolvido."))
                .andExpect(jsonPath("$.timestamp").exists());
    }
}
