package com.ada.biblioteca.controller.dto;

import com.ada.biblioteca.domain.StatusEmprestimo;

public record DevolucaoResponse(
        Long emprestimoId,
        StatusEmprestimo status,
        long diasAtraso,
        double valorMulta
) {
}
