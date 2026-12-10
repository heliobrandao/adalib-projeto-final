package com.ada.biblioteca.integration;

import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.domain.StatusEmprestimo;
import com.ada.biblioteca.repository.EmprestimoRepository;
import com.ada.biblioteca.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BibliotecaIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LivroRepository livroRepository;

    @Autowired
    private EmprestimoRepository emprestimoRepository;

    @BeforeEach
    void limparBanco() {
        emprestimoRepository.deleteAll();
        livroRepository.deleteAll();
    }

    @Test
    @DisplayName("Integração: cadastrar livro pela API e confirmar a gravação no H2")
    void deveCadastrarLivroEPersistirNoH2() throws Exception {
        mockMvc.perform(post("/api/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10001-1",
                                  "titulo": "Java na prática",
                                  "autor": "Ada Lovelace",
                                  "categoria": "TECNICO",
                                  "valorReposicao": 100.0,
                                  "copiasDisponiveis": 3
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/livros/978-85-01-10001-1"))
                .andExpect(jsonPath("$.isbn").value("978-85-01-10001-1"));

        var livroPersistido = livroRepository.findByIsbn("978-85-01-10001-1");

        assertTrue(livroPersistido.isPresent(), "O livro deveria existir no banco H2");
        assertEquals("Java na prática", livroPersistido.orElseThrow().getTitulo());
        assertEquals(3, livroPersistido.orElseThrow().getCopiasDisponiveis());
    }

    @Test
    @DisplayName("Integração: rejeitar ISBN duplicado pela API")
    void deveRejeitarIsbnDuplicado() throws Exception {
        cadastrarLivro("978-85-01-10002-2", 2);

        mockMvc.perform(post("/api/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10002-2",
                                  "titulo": "Outro título",
                                  "autor": "Outro autor",
                                  "categoria": "COMUM",
                                  "valorReposicao": 50.0,
                                  "copiasDisponiveis": 1
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        assertEquals(1, livroRepository.findAll().size());
    }

    @Test
    @DisplayName("Integração: realizar empréstimo pela API e diminuir a cópia no H2")
    void deveRealizarEmprestimoEBaixarCopiaNoH2() throws Exception {
        cadastrarLivro("978-85-01-10003-3", 2);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10003-3",
                                  "emailLeitor": "leitor@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.matchesPattern("/api/emprestimos/[0-9]+")))
                .andExpect(jsonPath("$.status").value("ATIVO"))
                .andExpect(jsonPath("$.emailLeitor").value("leitor@email.com"));

        var livro = livroRepository.findByIsbn("978-85-01-10003-3").orElseThrow();
        var emprestimos = emprestimoRepository.findByEmailLeitor("leitor@email.com");

        assertEquals(1, livro.getCopiasDisponiveis(), "Uma cópia deveria ter sido baixada no banco");
        assertEquals(1, emprestimos.size());
        assertEquals(StatusEmprestimo.ATIVO, emprestimos.get(0).getStatus());
    }

    @Test
    @DisplayName("Integração: devolver pela API e restaurar a cópia no H2")
    void deveRegistrarDevolucaoERestaurarCopiaNoH2() throws Exception {
        cadastrarLivro("978-85-01-10004-4", 1);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10004-4",
                                  "emailLeitor": "devolucao@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isCreated());

        Emprestimo emprestimo = emprestimoRepository
                .findByEmailLeitor("devolucao@email.com")
                .get(0);

        LocalDate dataDevolucao = emprestimo.getDataPrevistaDevolucao().plusDays(3);

        mockMvc.perform(patch("/api/emprestimos/{id}/devolver", emprestimo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataDevolucao": "%s",
                                  "leitorEstudante": false
                                }
                                """.formatted(dataDevolucao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DEVOLVIDO"))
                .andExpect(jsonPath("$.diasAtraso").value(3));

        Emprestimo emprestimoAtualizado = emprestimoRepository.findById(emprestimo.getId()).orElseThrow();
        var livroAtualizado = livroRepository.findByIsbn("978-85-01-10004-4").orElseThrow();

        assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimoAtualizado.getStatus());
        assertEquals(1, livroAtualizado.getCopiasDisponiveis(), "A devolução deveria restaurar a cópia");
    }

    @Test
    @DisplayName("Integração: consultar empréstimo inexistente")
    void deveRetornar404AoConsultarEmprestimoInexistente() throws Exception {
        mockMvc.perform(get("/api/emprestimos/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Integração: impedir quarto empréstimo ativo")
    void deveImpedirQuartoEmprestimoAtivo() throws Exception {
        cadastrarLivro("978-85-01-10005-5", 3);

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/emprestimos")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "isbn": "978-85-01-10005-5",
                                      "emailLeitor": "limite@email.com",
                                      "diasPrazo": 5
                                    }
                                    """))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10005-5",
                                  "emailLeitor": "limite@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));
    }

    @Test
    @DisplayName("Integração: listar e consultar livro por ISBN")
    void deveListarEConsultarLivroNoH2() throws Exception {
        cadastrarLivro("978-85-01-10006-6", 2);

        mockMvc.perform(get("/api/livros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isbn").value("978-85-01-10006-6"));

        mockMvc.perform(get("/api/livros/{isbn}", "978-85-01-10006-6"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo").value("Livro integrado"));

        assertTrue(livroRepository.findByIsbn("978-85-01-10006-6").isPresent());
    }

    @Test
    @DisplayName("Integração: retornar 404 ao consultar livro inexistente")
    void deveRetornar404AoConsultarLivroInexistente() throws Exception {
        mockMvc.perform(get("/api/livros/ISBN-INEXISTENTE"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        assertTrue(livroRepository.findByIsbn("ISBN-INEXISTENTE").isEmpty());
    }

    @Test
    @DisplayName("Integração: rejeitar empréstimo sem cópia disponível")
    void deveRejeitarEmprestimoSemCopia() throws Exception {
        cadastrarLivro("978-85-01-10007-7", 0);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10007-7",
                                  "emailLeitor": "sem-copia@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422));

        assertTrue(emprestimoRepository.findByEmailLeitor("sem-copia@email.com").isEmpty());
    }

    @Test
    @DisplayName("Integração: impedir devolução repetida do mesmo empréstimo")
    void deveImpedirDevolucaoRepetida() throws Exception {
        cadastrarLivro("978-85-01-10008-8", 1);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10008-8",
                                  "emailLeitor": "dupla-devolucao@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isCreated());

        Emprestimo emprestimo = emprestimoRepository
                .findByEmailLeitor("dupla-devolucao@email.com")
                .get(0);

        String dataDevolucao = emprestimo.getDataPrevistaDevolucao().toString();

        mockMvc.perform(patch("/api/emprestimos/{id}/devolver", emprestimo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataDevolucao": "%s",
                                  "leitorEstudante": false
                                }
                                """.formatted(dataDevolucao)))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/emprestimos/{id}/devolver", emprestimo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataDevolucao": "%s",
                                  "leitorEstudante": false
                                }
                                """.formatted(dataDevolucao)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value(org.hamcrest.Matchers.containsString("já foi devolvido")));

        var emprestimoAtualizado = emprestimoRepository.findById(emprestimo.getId()).orElseThrow();
        var livroAtualizado = livroRepository.findByIsbn("978-85-01-10008-8").orElseThrow();

        assertEquals(StatusEmprestimo.DEVOLVIDO, emprestimoAtualizado.getStatus());
        assertEquals(1, livroAtualizado.getCopiasDisponiveis(),
                "A segunda devolução não pode devolver outra cópia");
    }

    @Test
    @DisplayName("Integração: rejeitar devolução anterior à data do empréstimo")
    void deveRejeitarDevolucaoAnteriorAoEmprestimo() throws Exception {
        cadastrarLivro("978-85-01-10009-9", 1);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10009-9",
                                  "emailLeitor": "data-invalida@email.com",
                                  "diasPrazo": 5
                                }
                                """))
                .andExpect(status().isCreated());

        Emprestimo emprestimo = emprestimoRepository
                .findByEmailLeitor("data-invalida@email.com")
                .get(0);

        String dataInvalida = emprestimo.getDataEmprestimo().minusDays(1).toString();

        mockMvc.perform(patch("/api/emprestimos/{id}/devolver", emprestimo.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataDevolucao": "%s",
                                  "leitorEstudante": false
                                }
                                """.formatted(dataInvalida)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        var emprestimoPersistido = emprestimoRepository.findById(emprestimo.getId()).orElseThrow();
        var livroPersistido = livroRepository.findByIsbn("978-85-01-10009-9").orElseThrow();

        assertEquals(StatusEmprestimo.ATIVO, emprestimoPersistido.getStatus());
        assertEquals(0, livroPersistido.getCopiasDisponiveis(),
                "Uma devolução inválida não pode restaurar a cópia");
    }

    @Test
    @DisplayName("Integração: prazo omitido deve usar o padrão mínimo de 1 dia")
    void deveUsarPrazoPadraoQuandoDiasPrazoForOmitido() throws Exception {
        cadastrarLivro("978-85-01-10010-0", 1);

        mockMvc.perform(post("/api/emprestimos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "978-85-01-10010-0",
                                  "emailLeitor": "prazo-padrao@email.com"
                                }
                                """))
                .andExpect(status().isCreated());

        Emprestimo emprestimo = emprestimoRepository
                .findByEmailLeitor("prazo-padrao@email.com")
                .get(0);

        assertEquals(emprestimo.getDataEmprestimo().plusDays(1), emprestimo.getDataPrevistaDevolucao());
    }

    private void cadastrarLivro(String isbn, int copias) throws Exception {
        mockMvc.perform(post("/api/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "isbn": "%s",
                                  "titulo": "Livro integrado",
                                  "autor": "Autor integrado",
                                  "categoria": "TECNICO",
                                  "valorReposicao": 100.0,
                                  "copiasDisponiveis": %d
                                }
                                """.formatted(isbn, copias)))
                .andExpect(status().isCreated());
    }
}
