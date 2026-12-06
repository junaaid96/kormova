package dev.kormova.admin;

import dev.kormova.admin.AdminService.*;
import dev.kormova.common.PageResponse;
import dev.kormova.security.CurrentUser;
import dev.kormova.user.Role;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin: moderation & users")
public class AdminController {
    private final AdminService admin;

    public AdminController(AdminService admin) {
        this.admin = admin;
    }

    public record RejectRequest(@NotBlank @Size(max = 400) String note) {
    }

    @GetMapping("/jobs/pending")
    List<PendingJob> pending() {
        return admin.pending();
    }

    @PostMapping("/jobs/{id}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void approve(@PathVariable Long id) {
        admin.approve(id);
    }

    @PostMapping("/jobs/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reject(@PathVariable Long id, @Valid @RequestBody RejectRequest req) {
        admin.reject(id, req.note());
    }

    @GetMapping("/companies")
    List<CompanyRow> companies() {
        return admin.companies();
    }

    @PutMapping("/companies/{id}/verified")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void verify(@PathVariable Long id, @RequestParam boolean value) {
        admin.verify(id, value);
    }

    @GetMapping("/users")
    PageResponse<UserRow> users(@RequestParam(required = false) Role role, @RequestParam(required = false) String q,
                                @RequestParam(defaultValue = "0") int page) {
        return admin.users(role, q, page);
    }

    @PutMapping("/users/{id}/active")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void active(@PathVariable Long id, @RequestParam boolean value, Authentication auth) {
        admin.setActive(CurrentUser.require(auth), id, value);
    }

    @GetMapping("/reports")
    List<ReportRow> reports() {
        return admin.reports();
    }

    @PostMapping("/reports/{id}/resolve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void resolve(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean closeJob) {
        admin.resolveReport(id, closeJob);
    }
}
