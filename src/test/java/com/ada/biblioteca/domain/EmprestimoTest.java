package com.ada.biblioteca.domain;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;    

class EmprestimoTest {

    @Test
    @DisplayName("Deve finalizar devolução atualizando data, multa e status")
    void deveFinalizarDevolucao() {

        // Arrange
        LocalDate dataEmprestimo = LocalDate.of(2026, 12, 1);
        LocalDate dataPrevista = LocalDate.of(2026, 12, 8);
        LocalDate dataDevolucao = LocalDate.of(2026, 12, 10);

        Emprestimo emprestimo = new Emprestimo(
                null,
                null,
                "leitor@email.com",
                dataEmprestimo,
                dataPrevista,
                StatusEmprestimo.ATIVO
        );

        // Act
        emprestimo.finalizarDevolucao(dataDevolucao, 8.0);

        // Assert
        assertEquals(
                StatusEmprestimo.DEVOLVIDO,
                emprestimo.getStatus()
        );

        assertEquals(
                dataDevolucao,
                emprestimo.getDataDevolucaoReal()
        );

        assertEquals(
                8.0,
                emprestimo.getValorMulta()
        );
    }
}