package com.example.spacemission.repository;

import com.example.spacemission.model.Phase;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PhaseRepository extends JpaRepository<Phase, Long> {

    @Override
    @EntityGraph(attributePaths = {"mission"})
    Optional<Phase> findById(Long id);
}
