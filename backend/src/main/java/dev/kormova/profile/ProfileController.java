package dev.kormova.profile;

import dev.kormova.profile.ProfileDtos.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/candidate")
@Tag(name = "Candidate: profile & resumes")
public class ProfileController {
    private final ProfileService profiles;

    public ProfileController(ProfileService profiles) {
        this.profiles = profiles;
    }

    @GetMapping("/profile")
    ProfileView get(Authentication auth) {
        return profiles.view(CurrentUser.require(auth));
    }

    @PutMapping("/profile")
    ProfileView update(@Valid @RequestBody ProfileForm form, Authentication auth) {
        return profiles.update(CurrentUser.require(auth), form);
    }

    @PostMapping(value = "/resumes", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    ResumeView upload(@RequestPart("file") MultipartFile file, Authentication auth) {
        return profiles.upload(CurrentUser.require(auth), file);
    }

    @PutMapping("/resumes/{id}/default")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void makeDefault(@PathVariable Long id, Authentication auth) {
        profiles.makeDefault(CurrentUser.require(auth), id);
    }

    @DeleteMapping("/resumes/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable Long id, Authentication auth) {
        profiles.delete(CurrentUser.require(auth), id);
    }

    @GetMapping("/resumes/{id}/file")
    ResponseEntity<Resource> file(@PathVariable Long id, Authentication auth) {
        var r = profiles.ownResume(CurrentUser.require(auth), id);
        return download(r, profiles.file(r));
    }

    static ResponseEntity<Resource> download(Resume r, Resource body) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(r.getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(r.getFileName(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(body);
    }

    public static ResponseEntity<Resource> resumeDownload(Resume r, Resource body) {
        return download(r, body);
    }
}
