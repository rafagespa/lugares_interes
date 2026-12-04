package com.lugares.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lugares.model.Permiso;

public interface PermisoRepository extends JpaRepository<Permiso, Long> {
}
