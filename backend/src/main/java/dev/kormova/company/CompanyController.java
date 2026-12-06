package dev.kormova.company;

import dev.kormova.company.CompanyDtos.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Companies")
public class CompanyController {
    private final CompanyService companies;

    public CompanyController(CompanyService companies) {
        this.companies = companies;
    }

    @GetMapping("/api/companies")
    List<CompanySummary> list(@RequestParam(required = false) String q) {
        return companies.list(q);
    }

    @GetMapping("/api/companies/{slug}")
    CompanyDetail detail(@PathVariable String slug, Authentication auth) {
        var candidate = CurrentUser.hasRole(auth, "CANDIDATE") ? CurrentUser.id(auth).orElse(null) : null;
        return companies.detail(slug, candidate);
    }

    @GetMapping("/api/employer/company")
    CompanyDetail mine(Authentication auth) {
        return companies.mine(CurrentUser.require(auth));
    }

    @PutMapping("/api/employer/company")
    CompanyDetail update(@Valid @RequestBody CompanyForm form, Authentication auth) {
        return companies.update(CurrentUser.require(auth), form);
    }
}
