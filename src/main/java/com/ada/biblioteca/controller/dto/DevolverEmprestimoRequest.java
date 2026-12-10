package com.ada.biblioteca.controller.dto;

import java.time.LocalDate;

public record DevolverEmprestimoRequest(
        LocalDate dataDevolucao,
        boolean leitorEstudante
) {
}
