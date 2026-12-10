package com.ada.biblioteca.service;

import com.ada.biblioteca.domain.CategoriaLivro;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CalculadoraMultaAtrasoServiceTest {

    private CalculadoraMultaAtrasoService calculadora;

    @BeforeEach
    void setUp() {
        calculadora = new CalculadoraMultaAtrasoService();
    }

    @Test
    @DisplayName("Não deve cobrar multa quando não houver atraso")
    void deveRetornarMultaZeroSemAtraso() {

        // Arrange
        long diasAtraso = 0;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(0.0, multa);
    }

    @Test
    @DisplayName("Deve cobrar multa para livro comum com 3 dias de atraso")
    void deveCalcularMultaLivroComum() {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(6.0, multa);
    }

    @ParameterizedTest
    @ValueSource(longs = {1, 2})
    @DisplayName("Não deve cobrar multa durante o período de carência")
    void deveIsentarMultaDuranteCarencia(long diasAtraso) {

        // Arrange
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(0.0, multa);
    }

    @Test
    @DisplayName("Deve calcular multa para livro técnico")
    void deveCalcularMultaLivroTecnico() {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = CategoriaLivro.TECNICO;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(12.0, multa);
    }

    @Test
    @DisplayName("Deve calcular multa para livro raro")
    void deveCalcularMultaLivroRaro() {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = CategoriaLivro.RARO;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(30.0, multa);
    }

    @Test
    @DisplayName("Deve aplicar 50% de desconto para estudante")
    void deveAplicarDescontoEstudante() {

        // Arrange
        long diasAtraso = 4;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 100.0;
        boolean leitorEstudante = true;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(4.0, multa);
    }

    @Test
    @DisplayName("Não deve ultrapassar o valor de reposição do livro")
    void deveLimitarMultaAoValorReposicao() {

        // Arrange
        long diasAtraso = 10;
        CategoriaLivro categoria = CategoriaLivro.RARO;
        double valorReposicao = 50.0;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(50.0, multa);
    }

    @Test
    @DisplayName("Deve rejeitar dias de atraso negativos")
    void deveRejeitarDiasAtrasoNegativos() {

        // Arrange
        long diasAtraso = -1;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularMulta(
                        diasAtraso,
                        categoria,
                        valorReposicao,
                        leitorEstudante
                )
        );
    }

    @Test
    @DisplayName("Deve rejeitar categoria nula")
    void deveRejeitarCategoriaNula() {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = null;
        double valorReposicao = 100.0;
        boolean leitorEstudante = false;

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularMulta(
                        diasAtraso,
                        categoria,
                        valorReposicao,
                        leitorEstudante
                )
        );
    }

    @ParameterizedTest
    @ValueSource(doubles = {0.0, -10.0})
    @DisplayName("Deve rejeitar valor de reposição inválido")
    void deveRejeitarValorReposicaoInvalido(double valorReposicao) {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        boolean leitorEstudante = false;

        // Act & Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> calculadora.calcularMulta(
                        diasAtraso,
                        categoria,
                        valorReposicao,
                        leitorEstudante
                )
        );
    }

    @Test
    @DisplayName("Deve arredondar a multa para duas casas decimais")
    void deveArredondarMultaParaDuasCasas() {

        // Arrange
        long diasAtraso = 3;
        CategoriaLivro categoria = CategoriaLivro.COMUM;
        double valorReposicao = 5.678;
        boolean leitorEstudante = false;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(5.68, multa);
    }

    @Test
    @DisplayName("Não deve aplicar desconto de estudante em livro raro")
    void naoDeveAplicarDescontoLivroRaro() {

        // Arrange
        long diasAtraso = 4;
        CategoriaLivro categoria = CategoriaLivro.RARO;
        double valorReposicao = 100.0;
        boolean leitorEstudante = true;

        // Act
        double multa = calculadora.calcularMulta(
                diasAtraso,
                categoria,
                valorReposicao,
                leitorEstudante
        );

        // Assert
        assertEquals(40.0, multa);
    }

}