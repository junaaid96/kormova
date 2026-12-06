package dev.kormova.profile;

import dev.kormova.ai.SkillCatalog;
import dev.kormova.common.ApiException;
import dev.kormova.common.Csv;
import dev.kormova.job.ExperienceLevel;
import dev.kormova.profile.ProfileDtos.*;
import dev.kormova.storage.FileStorage;
import dev.kormova.user.User;
import dev.kormova.user.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class ProfileService {
    private final CandidateProfileRepository profiles;
    private final ExperienceRepository experiences;
    private final EducationRepository educations;
    private final ResumeRepository resumes;
    private final UserRepository users;
    private final SkillCatalog catalog;
    private final FileStorage storage;
    private final ResumeTextExtractor extractor;

    public ProfileService(CandidateProfileRepository profiles, ExperienceRepository experiences, EducationRepository educations,
                          ResumeRepository resumes, UserRepository users, SkillCatalog catalog, FileStorage storage,
                          ResumeTextExtractor extractor) {
        this.profiles = profiles;
        this.experiences = experiences;
        this.educations = educations;
        this.resumes = resumes;
        this.users = users;
        this.catalog = catalog;
        this.storage = storage;
        this.extractor = extractor;
    }

    CandidateProfile profileOf(Long userId) {
        return profiles.findById(userId).orElseGet(() -> {
            var user = users.findById(userId).orElseThrow(() -> ApiException.notFound("User"));
            var p = new CandidateProfile();
            p.setUser(user);
            return profiles.save(p);
        });
    }

    @Transactional
    public ProfileView view(Long userId) {
        return toView(profileOf(userId));
    }

    public ProfileView toView(CandidateProfile p) {
        var u = p.getUser();
        var exp = experiences.findByUserIdOrderBySortOrderAsc(p.getId()).stream()
                .map(e -> new ExperienceDto(e.getId(), e.getTitle(), e.getCompany(), e.getStartDate(), e.getEndDate(), e.isCurrent(), e.getDescription())).toList();
        var edu = educations.findByUserIdOrderBySortOrderAsc(p.getId()).stream()
                .map(e -> new EducationDto(e.getId(), e.getSchool(), e.getDegree(), e.getField(), e.getStartYear(), e.getEndYear())).toList();
        var files = resumes.findByUserIdOrderByUploadedAtDesc(p.getId()).stream().map(ResumeView::of).toList();
        return new ProfileView(u.getId(), u.getFullName(), u.getEmail(), u.getHeadline(), u.getLocation(), u.getPhone(),
                u.getAvatarColor(), p.getSummary(), p.getYearsExperience(), p.getExperienceLevel(), p.skillList(),
                p.getDesiredTitle(), p.getDesiredSalary(), p.getPreferredWorkMode(), p.isOpenToWork(), p.getLinkedinUrl(),
                p.getGithubUrl(), p.getPortfolioUrl(), exp, edu, files, completeness(u, p, exp.size(), edu.size(), files.size()));
    }

    static Completeness completeness(User u, CandidateProfile p, int exp, int edu, int files) {
        var tips = new ArrayList<String>();
        int score = 0;
        score += check(u.getHeadline() != null && !u.getHeadline().isBlank(), 10, "Add a headline that says what you do", tips);
        score += check(p.getSummary() != null && p.getSummary().length() >= 80, 15, "Write a short summary (2-3 sentences)", tips);
        score += check(p.skillList().size() >= 5, 20, "List at least 5 skills; they drive your match scores", tips);
        score += check(exp > 0, 20, "Add your work experience", tips);
        score += check(edu > 0, 10, "Add your education", tips);
        score += check(files > 0, 15, "Upload a resume (AI can fill your profile from it)", tips);
        score += check(p.getDesiredTitle() != null && !p.getDesiredTitle().isBlank(), 5, "Set the role you are looking for", tips);
        score += check(p.getLinkedinUrl() != null || p.getGithubUrl() != null || p.getPortfolioUrl() != null, 5, "Link your LinkedIn, GitHub or portfolio", tips);
        return new Completeness(score, tips);
    }

    private static int check(boolean ok, int points, String tip, List<String> tips) {
        if (!ok) tips.add(tip);
        return ok ? points : 0;
    }

    @Transactional
    public ProfileView update(Long userId, ProfileForm f) {
        var p = profileOf(userId);
        var u = p.getUser();
        u.setFullName(f.fullName().trim());
        u.setHeadline(f.headline());
        u.setLocation(f.location());
        u.setPhone(f.phone());
        p.setSummary(f.summary());
        p.setYearsExperience(f.yearsExperience());
        p.setExperienceLevel(ExperienceLevel.fromYears(f.yearsExperience()));
        p.setSkills(Csv.join(catalog.canonicalAll(f.skills())));
        p.setDesiredTitle(f.desiredTitle());
        p.setDesiredSalary(f.desiredSalary());
        p.setPreferredWorkMode(f.preferredWorkMode());
        p.setOpenToWork(f.openToWork());
        p.setLinkedinUrl(f.linkedinUrl());
        p.setGithubUrl(f.githubUrl());
        p.setPortfolioUrl(f.portfolioUrl());
        experiences.deleteByUserId(userId);
        educations.deleteByUserId(userId);
        experiences.flush();
        int i = 0;
        for (var e : f.experiences()) {
            var ex = new Experience();
            ex.setUserId(userId);
            ex.setTitle(e.title());
            ex.setCompany(e.company());
            ex.setStartDate(e.startDate());
            ex.setEndDate(e.current() ? null : e.endDate());
            ex.setCurrent(e.current());
            ex.setDescription(e.description());
            ex.setSortOrder(i++);
            experiences.save(ex);
        }
        i = 0;
        for (var e : f.educations()) {
            var ed = new Education();
            ed.setUserId(userId);
            ed.setSchool(e.school());
            ed.setDegree(e.degree());
            ed.setField(e.field());
            ed.setStartYear(e.startYear());
            ed.setEndYear(e.endYear());
            ed.setSortOrder(i++);
            educations.save(ed);
        }
        return toView(p);
    }

    @Transactional
    public ResumeView upload(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("Choose a file to upload");
        var ext = extractor.extension(file.getContentType(), file.getOriginalFilename());
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw ApiException.badRequest("Could not read the upload");
        }
        var text = extractor.extract(bytes, ext);
        var resume = new Resume();
        resume.setUserId(userId);
        var name = file.getOriginalFilename() == null ? "resume." + ext : file.getOriginalFilename().replaceAll("[\\\\/]", "_");
        resume.setFileName(name.length() > 200 ? name.substring(name.length() - 200) : name);
        resume.setContentType("pdf".equals(ext) ? "application/pdf" : "text/plain");
        resume.setSizeBytes(bytes.length);
        resume.setStorageKey(storage.store(bytes, ext));
        resume.setExtractedText(text);
        var existing = resumes.findByUserIdOrderByUploadedAtDesc(userId);
        existing.forEach(r -> r.setDefaultResume(false));
        resume.setDefaultResume(true);
        return ResumeView.of(resumes.save(resume));
    }

    @Transactional
    public void makeDefault(Long userId, Long resumeId) {
        var target = resumes.findByIdAndUserId(resumeId, userId).orElseThrow(() -> ApiException.notFound("Resume"));
        resumes.findByUserIdOrderByUploadedAtDesc(userId).forEach(r -> r.setDefaultResume(r.getId().equals(target.getId())));
    }

    @Transactional
    public void delete(Long userId, Long resumeId) {
        var r = resumes.findByIdAndUserId(resumeId, userId).orElseThrow(() -> ApiException.notFound("Resume"));
        resumes.delete(r);
        storage.delete(r.getStorageKey());
    }

    @Transactional(readOnly = true)
    public Resume ownResume(Long userId, Long resumeId) {
        return resumes.findByIdAndUserId(resumeId, userId).orElseThrow(() -> ApiException.notFound("Resume"));
    }

    public Resource file(Resume r) {
        return storage.load(r.getStorageKey());
    }
}
