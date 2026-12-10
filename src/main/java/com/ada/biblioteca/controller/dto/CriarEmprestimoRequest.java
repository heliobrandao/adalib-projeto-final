package com.ada.biblioteca.controller.dto;

public record CriarEmprestimoRequest(
        String isbn,
        String emailLeitor,
        Integer diasPrazo
) {
    public CriarEmprestimoRequest {
        if (diasPrazo == null) {
            diasPrazo = 1;
        }
    }
}
