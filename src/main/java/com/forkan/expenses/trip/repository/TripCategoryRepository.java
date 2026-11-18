package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripCategoryRepository extends JpaRepository<TripCategory, Long> {

    List<TripCategory> findByTripIdOrderByNameAsc(Long tripId);

    Optional<TripCategory> findByTripIdAndNameIgnoreCase(Long tripId, String name);

    boolean existsByTripIdAndNameIgnoreCase(Long tripId, String name);
}
