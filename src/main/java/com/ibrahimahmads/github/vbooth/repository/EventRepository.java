package com.ibrahimahmads.github.vbooth.repository;

import com.ibrahimahmads.github.vbooth.entity.Event;
import com.ibrahimahmads.github.vbooth.utils.enums.EventStatus;
import jakarta.persistence.LockModeType;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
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
    Page<Event> findAll(@NonNull Specification<Event> spec, @NonNull Pageable pageable);
    @EntityGraph(attributePaths = {"paket", "account"})
    Optional<Event> findBySlug(String slug);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") UUID id);
    @Modifying(clearAutomatically = true)
    @Query("""
    UPDATE Event e 
    SET e.eventStatus = :completedStatus
    WHERE e.eventStatus = :activeStatus
    AND e.eventDate < :cutOffDate
    """)
    int completedEventStatus(@Param("activeStatus") EventStatus statusActive,
                                  @Param("completedStatus") EventStatus statusCompleted,
                                  @Param("cutOffDate") LocalDate now);
    @EntityGraph(attributePaths = "paket")
    List<Event> findAllByEventStatusAndEventDateBefore(EventStatus status, LocalDate date);
}
