package com.forkan.expenses.project;

import com.forkan.expenses.security.AuthenticatedUserProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/projects")
public class ExpenseProjectController {

    private final ExpenseProjectService projectService;
    private final AuthenticatedUserProvider userProvider;

    public ExpenseProjectController(ExpenseProjectService projectService,
                                    AuthenticatedUserProvider userProvider) {
        this.projectService = projectService;
        this.userProvider = userProvider;
    }

    @GetMapping
    public List<ExpenseProjectResponse> getAll(@RequestParam(required = false) String month) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return projectService.listProjects(userId, month);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExpenseProjectResponse create(@Valid @RequestBody ExpenseProjectRequest request) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return projectService.createProject(request, userId);
    }

    @PutMapping("/{id}")
    public ExpenseProjectResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseProjectRequest request) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return projectService.updateProject(id, request, userId);
    }

    @PostMapping("/{id}/close")
    public ExpenseProjectResponse close(@PathVariable Long id) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return projectService.updateProjectStatus(id, "CLOSED", userId);
    }

    @PostMapping("/{id}/reopen")
    public ExpenseProjectResponse reopen(@PathVariable Long id) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        return projectService.updateProjectStatus(id, "ACTIVE", userId);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        String userId = userProvider != null ? userProvider.getCurrentUserSub() : null;
        projectService.deleteProject(id, userId);
    }
}
