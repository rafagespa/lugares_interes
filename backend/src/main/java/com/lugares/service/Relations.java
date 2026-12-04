package com.lugares.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import org.springframework.data.jpa.repository.JpaRepository;

import com.lugares.web.NotFoundException;

final class Relations {

    private Relations() {
    }

    static <T> Set<T> loadAll(List<Long> ids, JpaRepository<T, Long> repository, String name) {
        Set<Long> uniqueIds = new LinkedHashSet<>(ids);
        if (uniqueIds.isEmpty()) {
            return new HashSet<>();
        }
        List<T> found = repository.findAllById(uniqueIds);
        if (found.size() != uniqueIds.size()) {
            throw new NotFoundException("One or more " + name + " were not found");
        }
        return new HashSet<>(found);
    }

    static <T> T require(JpaRepository<T, Long> repository, Long id, String name) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(name + " " + id + " was not found"));
    }

    static <T, R> List<R> map(Collection<T> items, Function<T, R> mapper) {
        return items.stream().map(mapper).toList();
    }
}
