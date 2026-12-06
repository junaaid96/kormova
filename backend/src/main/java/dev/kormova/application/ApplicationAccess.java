package dev.kormova.application;

import dev.kormova.common.ApiException;
import dev.kormova.user.Role;
import dev.kormova.user.User;
import dev.kormova.user.UserRepository;
import org.springframework.stereotype.Component;

/** Central authorisation rules for an application thread: its candidate and the hiring company's team. */
@Component
public class ApplicationAccess {
    private final ApplicationRepository applications;
    private final UserRepository users;

    public ApplicationAccess(ApplicationRepository applications, UserRepository users) {
        this.applications = applications;
        this.users = users;
    }

    public Application participant(Long userId, Long applicationId) {
        var app = applications.findDetailed(applicationId).orElseThrow(() -> ApiException.notFound("Application"));
        if (app.getCandidate().getId().equals(userId) || isHiringTeam(user(userId), app)) return app;
        throw ApiException.notFound("Application");
    }

    public Application forEmployer(Long userId, Long applicationId) {
        var app = applications.findDetailed(applicationId).orElseThrow(() -> ApiException.notFound("Application"));
        if (!isHiringTeam(user(userId), app)) throw ApiException.notFound("Application");
        return app;
    }

    public Application forCandidate(Long userId, Long applicationId) {
        var app = applications.findDetailed(applicationId).orElseThrow(() -> ApiException.notFound("Application"));
        if (!app.getCandidate().getId().equals(userId)) throw ApiException.notFound("Application");
        return app;
    }

    public boolean isHiringTeam(User user, Application app) {
        return user.getRole() == Role.EMPLOYER && user.getCompany() != null
                && user.getCompany().getId().equals(app.getJob().getCompany().getId());
    }

    public User user(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }
}
