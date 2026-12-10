package com.ada.biblioteca.exception;

import java.time.LocalDateTime;

/**
 * Contrato padronizado de resposta de erro HTTP da API AdaLib.
 */
public record ApiErroResponse(
        int status,
        String erro,
        String mensagem,
        LocalDateTime timestamp
) {
}
