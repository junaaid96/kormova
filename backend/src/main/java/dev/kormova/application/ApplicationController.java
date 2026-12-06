package dev.kormova.application;

import dev.kormova.application.ApplicationDtos.*;
import dev.kormova.profile.ProfileController;
import dev.kormova.profile.ProfileService;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Applications & pipeline")
public class ApplicationController {
    private final ApplicationService applications;
    private final ProfileService profiles;

    public ApplicationController(ApplicationService applications, ProfileService profiles) {
        this.applications = applications;
        this.profiles = profiles;
    }

    // candidate
    @PostMapping("/api/candidate/jobs/{jobId}/apply")
    @ResponseStatus(HttpStatus.CREATED)
    CandidateApplication apply(@PathVariable Long jobId, @Valid @RequestBody ApplyRequest req, Authentication auth) {
        return applications.apply(CurrentUser.require(auth), jobId, req);
    }

    @GetMapping("/api/candidate/applications")
    List<CandidateApplication> mine(Authentication auth) {
        return applications.mine(CurrentUser.require(auth));
    }

    @PostMapping("/api/candidate/applications/{id}/withdraw")
    CandidateApplication withdraw(@PathVariable Long id, Authentication auth) {
        return applications.withdraw(CurrentUser.require(auth), id);
    }

    // employer
    @GetMapping("/api/employer/jobs/{jobId}/pipeline")
    Pipeline pipeline(@PathVariable Long jobId, Authentication auth) {
        return applications.pipeline(CurrentUser.require(auth), jobId);
    }

    @GetMapping("/api/employer/jobs/{jobId}/talent")
    List<TalentCard> talent(@PathVariable Long jobId, Authentication auth) {
        return applications.talent(CurrentUser.require(auth), jobId);
    }

    @GetMapping("/api/employer/applications/{id}")
    ApplicantDetail applicant(@PathVariable Long id, Authentication auth) {
        return applications.applicant(CurrentUser.require(auth), id);
    }

    @PatchMapping("/api/employer/applications/{id}/stage")
    ApplicantDetail move(@PathVariable Long id, @Valid @RequestBody StageMove move, Authentication auth) {
        return applications.move(CurrentUser.require(auth), id, move);
    }

    @PutMapping("/api/employer/applications/{id}/review")
    ApplicantDetail review(@PathVariable Long id, @Valid @RequestBody ReviewRequest req, Authentication auth) {
        return applications.review(CurrentUser.require(auth), id, req);
    }

    @GetMapping("/api/employer/applications/{id}/resume/file")
    ResponseEntity<Resource> resume(@PathVariable Long id, Authentication auth) {
        var r = applications.resumeForEmployer(CurrentUser.require(auth), id);
        return ProfileController.resumeDownload(r, profiles.file(r));
    }
}
