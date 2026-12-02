package com.ilgarscode.edurank.repository;

import com.ilgarscode.edurank.entity.Major;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MajorRepository
        extends JpaRepository<Major, Long> {

    Optional<Major> findByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCase(String name);
}
