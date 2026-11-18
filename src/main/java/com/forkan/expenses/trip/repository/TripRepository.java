package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.Trip;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TripRepository extends JpaRepository<Trip, Long> {

    @Query("SELECT DISTINCT t FROM Trip t " +
           "LEFT JOIN TripMember m ON t.id = m.tripId " +
           "WHERE (t.createdByUserId = :userId OR (m.userId = :userId AND m.status = 'ACTIVE')) " +
           "ORDER BY t.createdAt DESC")
    List<Trip> findAccessibleTripsForUser(@Param("userId") Long userId);

    List<Trip> findByCreatedByUserIdOrderByCreatedAtDesc(Long createdByUserId);
}
