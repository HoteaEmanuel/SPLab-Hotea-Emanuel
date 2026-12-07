package com.example.spacemission.repository;

import com.example.spacemission.model.ManeuverItem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ManeuverItemRepository extends JpaRepository<ManeuverItem, Long> {

    @Override
    @EntityGraph(attributePaths = {"maneuver", "maneuver.phase", "maneuver.phase.mission"})
    Optional<ManeuverItem> findById(Long id);
}
