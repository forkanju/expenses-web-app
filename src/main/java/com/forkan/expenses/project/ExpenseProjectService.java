package com.forkan.expenses.project;

import com.forkan.expenses.expense.ExpenseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

@Service
public class ExpenseProjectService {

    private static final Pattern MONTH_PATTERN = Pattern.compile("^\\d{4}-(0[1-9]|1[0-2])$");
    private static final DateTimeFormatter MONTH_LABEL_FORMAT =
            DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private final ExpenseProjectRepository projectRepository;
    private final ExpenseRepository expenseRepository;

    public ExpenseProjectService(ExpenseProjectRepository projectRepository,
                                 ExpenseRepository expenseRepository) {
        this.projectRepository = projectRepository;
        this.expenseRepository = expenseRepository;
    }

    public static String monthKeyFor(LocalDate date) {
        LocalDate effective = date != null ? date : LocalDate.now();
        return String.format("%04d-%02d", effective.getYear(), effective.getMonthValue());
    }

    public static String defaultProjectNameForMonth(String monthKey) {
        YearMonth ym = YearMonth.parse(monthKey);
        return ym.format(MONTH_LABEL_FORMAT);
    }

    @Transactional(readOnly = true)
    public List<ExpenseProjectResponse> listProjects(String userId, String month) {
        String normalizedMonth = normalizeOptionalMonth(month);
        List<ExpenseProject> projects;
        if (userId != null) {
            projects = normalizedMonth != null
                    ? projectRepository.findAllByUserIdAndProjectMonthOrderByNameAsc(userId, normalizedMonth)
                    : projectRepository.findAllByUserIdOrderByProjectMonthDescNameAsc(userId);
        } else {
            projects = normalizedMonth != null
                    ? projectRepository.findAllByProjectMonthOrderByNameAsc(normalizedMonth)
                    : projectRepository.findAllByOrderByProjectMonthDescNameAsc();
        }

        Map<Long, ProjectStats> statsByProjectId = loadStats(userId);
        return projects.stream()
                .map(project -> {
                    ProjectStats stats = statsByProjectId.getOrDefault(project.getId(), ProjectStats.EMPTY);
                    return ExpenseProjectResponse.from(project, stats.count(), stats.categoryCount(), stats.total());
                })
                .toList();
    }

    @Transactional
    public ExpenseProjectResponse createProject(ExpenseProjectRequest request, String userId) {
        String name = request.name().trim();
        String month = request.projectMonth().trim();
        String description = normalizeDescription(request.description());
        String status = normalizeStatus(request.status(), "ACTIVE");

        ensureNameIsAvailable(name, month, userId, null);
        ExpenseProject saved = projectRepository.save(
                new ExpenseProject(name, month, description, request.budget(), status, userId)
        );
        return ExpenseProjectResponse.from(saved, 0L, 0L, BigDecimal.ZERO);
    }

    @Transactional
    public ExpenseProjectResponse updateProject(Long id, ExpenseProjectRequest request, String userId) {
        ExpenseProject project = findProjectForUser(id, userId);
        String name = request.name().trim();
        String month = request.projectMonth().trim();
        String description = normalizeDescription(request.description());
        String status = normalizeStatus(request.status(), project.getStatus());

        ensureNameIsAvailable(name, month, userId, id);
        project.update(name, month, description, request.budget(), status);
        ExpenseProject saved = projectRepository.save(project);

        ProjectStats stats = loadStats(userId).getOrDefault(saved.getId(), ProjectStats.EMPTY);
        return ExpenseProjectResponse.from(saved, stats.count(), stats.categoryCount(), stats.total());
    }

    @Transactional
    public ExpenseProjectResponse updateProjectStatus(Long id, String targetStatus, String userId) {
        ExpenseProject project = findProjectForUser(id, userId);
        project.setStatus(normalizeStatus(targetStatus, "ACTIVE"));
        ExpenseProject saved = projectRepository.save(project);
        ProjectStats stats = loadStats(userId).getOrDefault(saved.getId(), ProjectStats.EMPTY);
        return ExpenseProjectResponse.from(saved, stats.count(), stats.categoryCount(), stats.total());
    }

    @Transactional
    public void deleteProject(Long id, String userId) {
        ExpenseProject project = findProjectForUser(id, userId);
        if (!"CLOSED".equalsIgnoreCase(project.getStatus())) {
            throw new ExpenseProjectInUseException(
                    "Only closed projects can be deleted. Please close \"" + project.getName() + "\" first."
            );
        }
        if (userId != null) {
            expenseRepository.deleteByProjectIdAndUserId(id, userId);
        } else {
            expenseRepository.deleteByProjectId(id);
        }
        projectRepository.delete(project);
    }

    @Transactional(readOnly = true)
    public ExpenseProject findProjectForUser(Long projectId, String userId) {
        if (userId != null) {
            return projectRepository.findByIdAndUserId(projectId, userId)
                    .orElseThrow(() -> new ExpenseProjectNotFoundException(projectId));
        }
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ExpenseProjectNotFoundException(projectId));
    }

    @Transactional
    public ExpenseProject findOrCreateDefaultProjectForDate(LocalDate date, String userId) {
        String monthKey = monthKeyFor(date);
        String defaultName = defaultProjectNameForMonth(monthKey);
        if (userId != null) {
            return projectRepository.findByNameIgnoreCaseAndProjectMonthAndUserId(defaultName, monthKey, userId)
                    .orElseGet(() -> projectRepository.save(
                            new ExpenseProject(defaultName, monthKey, "Expenses for " + defaultName, userId)
                    ));
        }
        return projectRepository.findByNameIgnoreCaseAndProjectMonthAndUserIdIsNull(defaultName, monthKey)
                .orElseGet(() -> projectRepository.save(
                        new ExpenseProject(defaultName, monthKey, "Expenses for " + defaultName, null)
                ));
    }

    private Map<Long, ProjectStats> loadStats(String userId) {
        List<Object[]> rows = userId != null
                ? expenseRepository.summarizeByProjectForUser(userId)
                : expenseRepository.summarizeByProject();
        Map<Long, ProjectStats> statsMap = new HashMap<>();
        for (Object[] row : rows) {
            Long projectId = (Long) row[0];
            long count = row[1] != null ? ((Number) row[1]).longValue() : 0L;
            long categoryCount = row[2] != null ? ((Number) row[2]).longValue() : 0L;
            BigDecimal total = row[3] != null ? (BigDecimal) row[3] : BigDecimal.ZERO;
            statsMap.put(projectId, new ProjectStats(count, categoryCount, total));
        }
        return statsMap;
    }

    private void ensureNameIsAvailable(String name, String month, String userId, Long excludeId) {
        if (userId != null) {
            projectRepository.findByNameIgnoreCaseAndProjectMonthAndUserId(name, month, userId)
                    .filter(existing -> excludeId == null || !existing.getId().equals(excludeId))
                    .ifPresent(existing -> {
                        throw new IllegalArgumentException(
                                "A project named \"" + name + "\" already exists in " + defaultProjectNameForMonth(month)
                        );
                    });
            return;
        }
        projectRepository.findByNameIgnoreCaseAndProjectMonthAndUserIdIsNull(name, month)
                .filter(existing -> excludeId == null || !existing.getId().equals(excludeId))
                .ifPresent(existing -> {
                    throw new IllegalArgumentException(
                            "A project named \"" + name + "\" already exists in " + defaultProjectNameForMonth(month)
                    );
                });
    }

    private String normalizeOptionalMonth(String month) {
        if (month == null || month.isBlank()) {
            return null;
        }
        String trimmed = month.trim();
        if (!MONTH_PATTERN.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("Month filter must be in YYYY-MM format");
        }
        return trimmed;
    }

    private String normalizeDescription(String description) {
        if (description == null || description.isBlank()) {
            return null;
        }
        return description.trim();
    }

    private String normalizeStatus(String status, String fallback) {
        if (status == null || status.isBlank()) {
            return fallback != null && !fallback.isBlank() ? fallback : "ACTIVE";
        }
        String upper = status.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(upper) && !"CLOSED".equals(upper)) {
            throw new IllegalArgumentException("Project status must be ACTIVE or CLOSED");
        }
        return upper;
    }

    private record ProjectStats(long count, long categoryCount, BigDecimal total) {
        private static final ProjectStats EMPTY = new ProjectStats(0L, 0L, BigDecimal.ZERO);
    }
}
