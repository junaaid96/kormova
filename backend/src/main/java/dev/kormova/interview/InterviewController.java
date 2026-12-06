package dev.kormova.interview;

import dev.kormova.interview.InterviewService.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Tag(name = "Interviews")
public class InterviewController {
    private final InterviewService interviews;

    public InterviewController(InterviewService interviews) {
        this.interviews = interviews;
    }

    @PostMapping("/api/employer/interviews")
    @ResponseStatus(HttpStatus.CREATED)
    InterviewView schedule(@Valid @RequestBody ScheduleRequest req, Authentication auth) {
        return interviews.schedule(CurrentUser.require(auth), req);
    }

    @PatchMapping("/api/employer/interviews/{id}")
    InterviewView status(@PathVariable Long id, @Valid @RequestBody StatusRequest req, Authentication auth) {
        return interviews.setStatus(CurrentUser.require(auth), id, req.status());
    }

    @GetMapping("/api/employer/interviews")
    List<InterviewView> employer(Authentication auth) {
        return interviews.forEmployer(CurrentUser.require(auth));
    }

    @GetMapping("/api/candidate/interviews")
    List<InterviewView> candidate(Authentication auth) {
        return interviews.forCandidate(CurrentUser.require(auth));
    }

    @GetMapping("/api/interviews/{id}.ics")
    ResponseEntity<String> ics(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/calendar; charset=utf-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"kormova-interview-" + id + ".ics\"")
                .body(interviews.ics(CurrentUser.require(auth), id));
    }
}
