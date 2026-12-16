package com.ibrahimahmads.github.vbooth.repository;

import com.ibrahimahmads.github.vbooth.entity.Event;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EventRepository extends JpaRepository<Event, UUID> , JpaSpecificationExecutor<Event> {
    @EntityGraph(attributePaths = {"paket", "account"})
    Optional<Event> findByid(UUID id);
    @EntityGraph(attributePaths = {"paket", "account"})
    Optional<Event> findByIdAndAccount_Id(UUID id, UUID accountId);
    Boolean existsBySlug(String slug);
    Boolean existsByEventName(String eventName);
    @Override
    @EntityGraph(attributePaths = {"paket", "account"})
    Page<Event> findAll(Specification<Event> spec, Pageable pageable);
    @EntityGraph(attributePaths = {"paket", "account"})
    Optional<Event> findBySlug(String slug);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") UUID id);
}
