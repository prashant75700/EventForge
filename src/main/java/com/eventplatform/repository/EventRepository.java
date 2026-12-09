package com.eventplatform.repository;

import com.eventplatform.entity.Event;
import com.eventplatform.entity.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Event} entities.
 */
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findByOrganizationId(Long organizationId);

    List<Event> findByStatus(EventStatus status);

    @Query("SELECT e FROM Event e JOIN FETCH e.organization WHERE e.status = :status ORDER BY e.eventDate ASC")
    List<Event> findAllByStatusWithOrganization(@Param("status") EventStatus status);

    @Query("SELECT e FROM Event e JOIN FETCH e.organization WHERE e.organization.id = :organizationId ORDER BY e.createdAt DESC")
    List<Event> findAllByOrganizationIdWithOrganization(@Param("organizationId") Long organizationId);

    @Query("SELECT e FROM Event e JOIN FETCH e.organization WHERE e.id = :id")
    Optional<Event> findByIdWithOrganization(@Param("id") Long id);
}
