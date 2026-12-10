package com.ada.biblioteca.ui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.edge.EdgeDriverService;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BibliotecaSeleniumTest {

    @LocalServerPort
    private int porta;

    private WebDriver driver;
    private BibliotecaPage pagina;

@BeforeEach
void setUp() {

    EdgeOptions options = new EdgeOptions();
    options.addArguments("--headless=new");

    EdgeDriverService service = new EdgeDriverService.Builder()
            .usingDriverExecutable(
                    new java.io.File(
                            "C:\\Desenvolvimento\\app\\selenium\\msedgedriver.exe"
                    )
            )
            .build();

    driver = new EdgeDriver(service, options);

    pagina = new BibliotecaPage(driver);

    pagina.abrir(
            "http://localhost:" + porta + "/biblioteca.html"
    );
}

    @AfterEach
    void tearDown() {
        if (driver != null) {
            driver.quit();
        }
    }

    @Test
    @DisplayName("Deve abrir o portal e exibir o catálogo de livros")
    void deveAbrirPortalBiblioteca() {

        // Act
        String titulo = pagina.obterTitulo();
        boolean catalogoVisivel = pagina.catalogoEstaVisivel();

        // Assert
        assertEquals("AdaLib — Portal da Biblioteca", titulo);
        assertTrue(catalogoVisivel);
    }

    @Test
    @DisplayName("Deve cadastrar livro e exibir mensagem de sucesso")
    void deveCadastrarLivroComSucesso() {

        // Arrange
        String isbn = "978-85-12345-67-8";
        String titulo = "Java com Selenium";
        String autor = "Autor Teste";
        String categoria = "TECNICO";

        // Act
        pagina.cadastrarLivro(
                isbn,
                titulo,
                autor,
                categoria
        );

        String mensagem = pagina.aguardarMensagemCadastro();

        // Assert
        assertTrue(mensagem.contains("cadastrado com sucesso"));
        assertTrue(mensagem.contains(titulo));
        assertTrue(mensagem.contains(isbn));
    }

    @Test
    @DisplayName("Deve exibir erro ao cadastrar livro sem título")
    void deveExibirErroCadastroSemTitulo() {

        // Arrange
        String isbn = "978-85-99999-99-9";
        String titulo = "";
        String autor = "Autor Teste";
        String categoria = "COMUM";

        // Act
        pagina.cadastrarLivro(
                isbn,
                titulo,
                autor,
                categoria
        );

        String mensagem = pagina.aguardarMensagemErroCadastro();

        // Assert
        assertFalse(mensagem.isBlank());
    }

    @Test
    @DisplayName("Deve simular multa com desconto para estudante")
    void deveSimularMultaComDescontoEstudante() {

        // Arrange
        int diasAtraso = 4;
        String categoria = "TECNICO";
        double valorReposicao = 100.0;
        boolean estudante = true;

        // Act
        pagina.simularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                estudante
        );

        String resultado = pagina.aguardarResultadoMulta();

        // Assert
        assertEquals("R$ 8.00", resultado);
    }

}