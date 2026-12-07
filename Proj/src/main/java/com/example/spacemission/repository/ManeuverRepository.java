package com.example.spacemission.repository;

import com.example.spacemission.model.Maneuver;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ManeuverRepository extends JpaRepository<Maneuver, Long> {

    @Override
    @EntityGraph(attributePaths = {"phase", "phase.mission"})
    Optional<Maneuver> findById(Long id);
}
