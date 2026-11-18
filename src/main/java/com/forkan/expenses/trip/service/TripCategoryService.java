package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.TripCategoryRequest;
import com.forkan.expenses.trip.dto.TripCategoryResponse;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripCategory;
import com.forkan.expenses.trip.exception.TripCategoryNotFoundException;
import com.forkan.expenses.trip.exception.TripConflictException;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TripCategoryService {

    public static final List<String> DEFAULT_CATEGORIES = List.of(
            "Transportation",
            "Accommodation",
            "Food",
            "Shopping",
            "Tickets",
            "Activities",
            "Other"
    );

    private final TripCategoryRepository categoryRepository;
    private final TripSecurityService securityService;

    public TripCategoryService(TripCategoryRepository categoryRepository,
                               TripSecurityService securityService) {
        this.categoryRepository = categoryRepository;
        this.securityService = securityService;
    }

    @Transactional
    public void initializeDefaultCategories(Long tripId) {
        for (String catName : DEFAULT_CATEGORIES) {
            if (!categoryRepository.existsByTripIdAndNameIgnoreCase(tripId, catName)) {
                categoryRepository.save(new TripCategory(tripId, catName));
            }
        }
    }

    @Transactional(readOnly = true)
    public List<TripCategoryResponse> getCategories(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        return categoryRepository.findByTripIdOrderByNameAsc(tripId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TripCategoryResponse addCategory(Long tripId, TripCategoryRequest request, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);
        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot add categories to a completed trip");
        }

        String name = request.name() != null ? request.name().trim() : "";
        if (name.isBlank()) {
            throw new TripValidationException("Category name cannot be blank");
        }

        if (categoryRepository.existsByTripIdAndNameIgnoreCase(tripId, name)) {
            throw new TripConflictException("Category '" + name + "' already exists in this trip");
        }

        TripCategory category = categoryRepository.save(new TripCategory(tripId, name));
        return toResponse(category);
    }

    @Transactional(readOnly = true)
    public TripCategory getCategoryOrThrow(Long tripId, Long categoryId) {
        return categoryRepository.findById(categoryId)
                .filter(c -> c.getTripId().equals(tripId))
                .orElseThrow(() -> new TripCategoryNotFoundException("Category not found with id: " + categoryId + " in this trip"));
    }

    private TripCategoryResponse toResponse(TripCategory category) {
        return new TripCategoryResponse(
                category.getId(),
                category.getTripId(),
                category.getName(),
                category.getCreatedAt()
        );
    }
}
