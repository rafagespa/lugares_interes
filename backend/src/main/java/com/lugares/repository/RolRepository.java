package com.lugares.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.lugares.model.Rol;

public interface RolRepository extends JpaRepository<Rol, Long> {

    @Query("""
            select distinct p.nombre
            from Rol r
            join r.permisos p
            where r.nombre in :roleNames
            """)
    List<String> findPermisoNombresByRolNombres(@Param("roleNames") Collection<String> roleNames);
}
