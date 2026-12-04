package com.lugares.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lugares.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {
}
