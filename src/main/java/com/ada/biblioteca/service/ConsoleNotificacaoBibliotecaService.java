package com.ada.biblioteca.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * Implementação padrão de notificação via log para execução local e testes de integração.
 */
@Service
public class ConsoleNotificacaoBibliotecaService implements NotificacaoBibliotecaService {

    private static final Logger log = LoggerFactory.getLogger(ConsoleNotificacaoBibliotecaService.class);

    @Override
    public void notificarEmprestimo(String emailLeitor, String tituloLivro, LocalDate dataPrevistaDevolucao) {
        log.info("Notificação enviada para {}: empréstimo do livro '{}' com devolução prevista em {}.",
                emailLeitor, tituloLivro, dataPrevistaDevolucao);
    }
}
