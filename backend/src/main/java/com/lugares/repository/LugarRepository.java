package com.lugares.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lugares.model.Lugar;

public interface LugarRepository extends JpaRepository<Lugar, Long> {
}
