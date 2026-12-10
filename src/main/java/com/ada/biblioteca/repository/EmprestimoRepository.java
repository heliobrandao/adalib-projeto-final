package com.ada.biblioteca.repository;

import com.ada.biblioteca.domain.Emprestimo;
import com.ada.biblioteca.domain.StatusEmprestimo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmprestimoRepository extends JpaRepository<Emprestimo, Long> {

    long countByEmailLeitorAndStatus(String emailLeitor, StatusEmprestimo status);

    List<Emprestimo> findByEmailLeitor(String emailLeitor);
}
