package com.ada.biblioteca.service;

import java.time.LocalDate;

/**
 * Contrato de serviço externo de notificação aos leitores (mockado nos testes unitários).
 */
public interface NotificacaoBibliotecaService {

    void notificarEmprestimo(String emailLeitor, String tituloLivro, LocalDate dataPrevistaDevolucao);
}
