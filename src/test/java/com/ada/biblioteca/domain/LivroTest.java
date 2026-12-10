package com.ada.biblioteca.domain;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.DisplayName;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;

public class LivroTest {

    private Livro livro;

    @BeforeEach
    void setUp() {
        livro = new Livro(
                null,
                "ISBN-001",
                "Clean Code",
                "Robert C. Martin",
                CategoriaLivro.TECNICO,
                120.0,
                5
        );
    }

    @Test 
    @DisplayName ("Deve diminuir a quantidade de livros disponíveis")
    public void testDiminuirQuantidade() {
        // Arrange
        Livro livro = new Livro(
            null,
            "ISBN-001",
            "Clean Code",
            "Robert C. Martin",
            CategoriaLivro.TECNICO,
            120.0,
            5
        );

        // Act
        livro.decrementarCopia();

        // Assert
        assertEquals(4, livro.getCopiasDisponiveis());
    }

    @Test
    @DisplayName("Não deve permitir decrementar livro sem cópias disponíveis")
    void testDecrementarSemCopias() {

        // Arrange
        Livro livro = new Livro(
                null,
                "ISBN-002",
                "Java Efetivo",
                "Joshua Bloch",
                CategoriaLivro.TECNICO,
                150.0,
                0
        );

        // Act & Assert
        assertThrows(
                IllegalStateException.class,
                () -> livro.decrementarCopia()
        );
    }

    @ParameterizedTest
    @CsvSource({
        "1, 0",
        "2, 1",
        "5, 4",
        "10, 9"
    })
    @DisplayName("Deve decrementar corretamente diferentes quantidades")
    void testDecrementarQuantidadeParametrizado(
            int quantidadeInicial,
            int quantidadeEsperada) {

        // Arrange
        Livro livro = new Livro(
                null,
                "ISBN-003",
                "Java Efetivo",
                "Joshua Bloch",
                CategoriaLivro.TECNICO,
                150.0,
                quantidadeInicial
        );

        // Act
        livro.decrementarCopia();

        // Assert
        assertEquals(quantidadeEsperada, livro.getCopiasDisponiveis());
    }

    @Test
    @DisplayName("Deve decrementar duas cópias disponíveis")
    void testDecrementarDuasCopias() {

        // Arrange
        // O livro já foi criado pelo @BeforeEach

        // Act
        livro.decrementarCopia();
        livro.decrementarCopia();

        // Assert
        assertEquals(3, livro.getCopiasDisponiveis());
    }

    @Test
    @DisplayName("Deve incrementar a quantidade de cópias disponíveis")
    void testIncrementarCopia() {

        // Arrange
        // O @BeforeEach já criou um livro com 5 cópias.

        // Act
        livro.incrementarCopia();

        // Assert
        assertEquals(6, livro.getCopiasDisponiveis());
    }

    @Test
    @DisplayName("Não deve permitir criar livro com quantidade negativa")
    void testCriarLivroComQuantidadeNegativa() {

        // Act & Assert
        assertThrows(
            IllegalArgumentException.class,
            () -> new Livro(
                null,
                "ISBN-004",
                "Java",
                "Autor",
                CategoriaLivro.TECNICO,
                100.0,
                -5
            )
        );
    }
}
