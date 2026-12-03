package com.ibrahimahmads.github.vbooth.repository;

import com.ibrahimahmads.github.vbooth.entity.Frame;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface FrameRepository extends JpaRepository<Frame, UUID> {
    List<Frame> findAllByEventId(UUID eventId);
    Optional<Frame> findByid(UUID id);
}
