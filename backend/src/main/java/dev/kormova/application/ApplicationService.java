package dev.kormova.application;

import dev.kormova.ai.match.MatchService;
import dev.kormova.application.ApplicationDtos.*;
import dev.kormova.application.ApplicationEvents.StageChanged;
import dev.kormova.application.ApplicationEvents.Submitted;
import dev.kormova.common.ApiException;
import dev.kormova.interview.Interview;
import dev.kormova.interview.InterviewRepository;
import dev.kormova.job.JobMapper;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobService;
import dev.kormova.messaging.MessageRepository;
import dev.kormova.profile.*;
import dev.kormova.profile.ProfileDtos.ResumeView;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ApplicationService {
    private final ApplicationRepository applications;
    private final ApplicationEventRepository history;
    private final ApplicationWorkflow workflow;
    private final ApplicationAccess access;
    private final JobRepository jobs;
    private final JobService jobService;
    private final ResumeRepository resumes;
    private final CandidateProfileRepository profiles;
    private final ProfileService profileService;
    private final InterviewRepository interviews;
    private final MessageRepository messages;
    private final MatchService match;
    private final ApplicationEventPublisher events;

    public ApplicationService(ApplicationRepository applications, ApplicationEventRepository history, ApplicationWorkflow workflow,
                              ApplicationAccess access, JobRepository jobs, JobService jobService, ResumeRepository resumes,
                              CandidateProfileRepository profiles, ProfileService profileService, InterviewRepository interviews,
                              MessageRepository messages, MatchService match, ApplicationEventPublisher events) {
        this.applications = applications;
        this.history = history;
        this.workflow = workflow;
        this.access = access;
        this.jobs = jobs;
        this.jobService = jobService;
        this.resumes = resumes;
        this.profiles = profiles;
        this.profileService = profileService;
        this.interviews = interviews;
        this.messages = messages;
        this.match = match;
        this.events = events;
    }

    // ---------------- candidate

    @Transactional
    public CandidateApplication apply(Long candidateId, Long jobId, ApplyRequest req) {
        var job = jobs.findById(jobId).orElseThrow(() -> ApiException.notFound("Job"));
        if (!job.isOpen()) throw ApiException.conflict("This job is no longer accepting applications");
        if (applications.existsByJobIdAndCandidateId(jobId, candidateId)) throw ApiException.conflict("You have already applied to this job");
        var candidate = access.user(candidateId);
        var resume = req.resumeId() != null
                ? resumes.findByIdAndUserId(req.resumeId(), candidateId).orElseThrow(() -> ApiException.notFound("Resume"))
                : resumes.findFirstByUserIdAndDefaultResumeTrue(candidateId).orElse(null);
        var app = new Application();
        app.setJob(job);
        app.setCandidate(candidate);
        app.setResume(resume);
        app.setCoverLetter(req.coverLetter() == null || req.coverLetter().isBlank() ? null : req.coverLetter().trim());
        app.setMatchScore(profiles.findById(candidateId).map(p -> match.score(p, job).score()).orElse(null));
        applications.save(app);
        history.save(new ApplicationEvent(app.getId(), null, ApplicationStage.APPLIED, candidateId, "Application submitted"));
        events.publishEvent(new Submitted(app.getId()));
        return toCandidateView(app, history.findByApplicationIdOrderByCreatedAtAsc(app.getId()), List.of(), 0);
    }

    @Transactional(readOnly = true)
    public List<CandidateApplication> mine(Long candidateId) {
        var list = applications.findForCandidate(candidateId);
        var unread = unread(list.stream().map(Application::getId).toList(), candidateId);
        return list.stream().map(a -> toCandidateView(a, history.findByApplicationIdOrderByCreatedAtAsc(a.getId()),
                interviews.findByApplicationIdOrderByScheduledAtAsc(a.getId()), unread.getOrDefault(a.getId(), 0L))).toList();
    }

    @Transactional
    public CandidateApplication withdraw(Long candidateId, Long applicationId) {
        var app = access.forCandidate(candidateId, applicationId);
        workflow.ensureCandidateWithdraw(app.getStage());
        var from = app.getStage();
        changeStage(app, ApplicationStage.WITHDRAWN, candidateId, "Withdrawn by candidate");
        events.publishEvent(new StageChanged(app.getId(), from, ApplicationStage.WITHDRAWN, candidateId));
        return toCandidateView(app, history.findByApplicationIdOrderByCreatedAtAsc(app.getId()),
                interviews.findByApplicationIdOrderByScheduledAtAsc(app.getId()), 0);
    }

    private CandidateApplication toCandidateView(Application a, List<ApplicationEvent> events, List<Interview> ivs, long unread) {
        var next = ivs.stream().filter(i -> i.getStatus() == Interview.Status.SCHEDULED && i.getScheduledAt().isAfter(Instant.now()))
                .findFirst().map(ApplicationService::brief).orElse(null);
        return new CandidateApplication(a.getId(), JobMapper.card(a.getJob(), a.getMatchScore(), false, true), a.getStage(),
                a.getStage().label(), a.getMatchScore(), a.getCreatedAt(), a.getStageChangedAt(), timeline(events, a.getCandidate().getId()),
                next, unread, a.getStage().isActive(), a.getCoverLetter());
    }

    // ---------------- employer

    @Transactional(readOnly = true)
    public Pipeline pipeline(Long employerId, Long jobId) {
        var job = jobService.owned(employerId, jobId);
        var list = applications.findForJob(jobId);
        var ids = list.stream().map(Application::getId).toList();
        var unread = unread(ids, employerId);
        var profilesById = profiles.findAllById(list.stream().map(a -> a.getCandidate().getId()).toList()).stream()
                .collect(Collectors.toMap(CandidateProfile::getId, p -> p));
        var cards = list.stream().filter(a -> a.getStage() != ApplicationStage.WITHDRAWN).map(a -> {
            var c = a.getCandidate();
            var p = profilesById.get(c.getId());
            var skills = p == null ? List.<String>of() : p.skillList();
            var next = interviews.findByApplicationIdOrderByScheduledAtAsc(a.getId()).stream()
                    .filter(i -> i.getStatus() == Interview.Status.SCHEDULED && i.getScheduledAt().isAfter(Instant.now()))
                    .findFirst().map(Interview::getScheduledAt).orElse(null);
            return new PipelineCard(a.getId(), c.getId(), c.getFullName(), c.getAvatarColor(), c.getHeadline(), c.getLocation(),
                    a.getMatchScore(), a.getRating(), a.getStage(), a.getCreatedAt(), a.getStageChangedAt(),
                    skills.subList(0, Math.min(4, skills.size())), a.getResume() != null, unread.getOrDefault(a.getId(), 0L), next,
                    (int) Duration.between(a.getStageChangedAt(), Instant.now()).toDays());
        }).toList();
        var columns = ApplicationStage.BOARD.stream().map(stage -> new PipelineColumn(stage, stage.label(),
                cards.stream().filter(c -> c.stage() == stage)
                        .sorted(Comparator.comparing(PipelineCard::matchScore, Comparator.nullsLast(Comparator.reverseOrder())))
                        .toList())).toList();
        return new Pipeline(job.getId(), job.getTitle(), job.getSlug(), job.getStatus().name(), cards.size(), columns);
    }

    @Transactional(readOnly = true)
    public ApplicantDetail applicant(Long employerId, Long applicationId) {
        var a = access.forEmployer(employerId, applicationId);
        var profile = profiles.findById(a.getCandidate().getId()).orElse(null);
        var matchResult = profile == null ? null : match.score(profile, a.getJob());
        var ivs = interviews.findByApplicationIdOrderByScheduledAtAsc(a.getId()).stream().map(ApplicationService::brief).toList();
        var allowed = EnumSet.copyOf(a.getStage().next().isEmpty() ? EnumSet.noneOf(ApplicationStage.class) : a.getStage().next());
        allowed.remove(ApplicationStage.WITHDRAWN);
        return new ApplicantDetail(a.getId(), a.getJob().getId(), a.getJob().getTitle(), a.getStage(), a.getMatchScore(), matchResult,
                a.getRating(), a.getEmployerNotes(), a.getCoverLetter(), a.getCreatedAt(),
                profile == null ? null : profileService.toView(profile), a.getResume() == null ? null : ResumeView.of(a.getResume()),
                timeline(history.findByApplicationIdOrderByCreatedAtAsc(a.getId()), a.getCandidate().getId()), ivs, allowed);
    }

    @Transactional
    public ApplicantDetail move(Long employerId, Long applicationId, StageMove move) {
        var a = access.forEmployer(employerId, applicationId);
        var from = a.getStage();
        workflow.ensureEmployerMove(from, move.stage());
        changeStage(a, move.stage(), employerId, move.note());
        events.publishEvent(new StageChanged(a.getId(), from, move.stage(), employerId));
        return applicant(employerId, applicationId);
    }

    /** Moves an application forward to INTERVIEW when an interview is booked (used by the interview service). */
    @Transactional
    public void ensureInterviewStage(Application a, Long actorId) {
        var from = a.getStage();
        if (from == ApplicationStage.APPLIED || from == ApplicationStage.SCREENING) {
            changeStage(a, ApplicationStage.INTERVIEW, actorId, "Interview scheduled");
            events.publishEvent(new StageChanged(a.getId(), from, ApplicationStage.INTERVIEW, actorId));
        }
    }

    @Transactional
    public ApplicantDetail review(Long employerId, Long applicationId, ReviewRequest req) {
        var a = access.forEmployer(employerId, applicationId);
        a.setRating(req.rating());
        a.setEmployerNotes(req.notes());
        return applicant(employerId, applicationId);
    }

    @Transactional(readOnly = true)
    public Resume resumeForEmployer(Long employerId, Long applicationId) {
        var a = access.forEmployer(employerId, applicationId);
        if (a.getResume() == null) throw ApiException.notFound("Resume");
        return a.getResume();
    }

    /** AI talent discovery: open-to-work candidates ranked by explainable match for one of the employer's jobs. */
    @Transactional(readOnly = true)
    public List<TalentCard> talent(Long employerId, Long jobId) {
        var job = jobService.owned(employerId, jobId);
        var applied = applications.findForJob(jobId).stream().map(a -> a.getCandidate().getId()).collect(Collectors.toSet());
        var open = profiles.findAll().stream().filter(CandidateProfile::isOpenToWork).toList();
        var ranked = match.rankCandidates(job, open);
        return open.stream()
                .map(p -> {
                    var r = ranked.get(p.getId());
                    var u = p.getUser();
                    var skills = p.skillList();
                    return new TalentCard(p.getId(), u.getFullName(), u.getAvatarColor(), u.getHeadline(), u.getLocation(),
                            p.getYearsExperience(), skills.subList(0, Math.min(6, skills.size())), r.score(), r.label(),
                            r.matchedSkills(), applied.contains(p.getId()));
                })
                .sorted(Comparator.comparing(TalentCard::matchScore).reversed())
                .limit(12).toList();
    }

    // ---------------- shared helpers

    private void changeStage(Application a, ApplicationStage to, Long actorId, String note) {
        var from = a.getStage();
        a.setStage(to);
        a.setStageChangedAt(Instant.now());
        history.save(new ApplicationEvent(a.getId(), from, to, actorId, note));
    }

    private Map<Long, Long> unread(List<Long> applicationIds, Long userId) {
        if (applicationIds.isEmpty()) return Map.of();
        return messages.unreadByApplication(applicationIds, userId).stream()
                .collect(Collectors.toMap(MessageRepository.UnreadCount::getApplicationId, MessageRepository.UnreadCount::getTotal));
    }

    static List<TimelineItem> timeline(List<ApplicationEvent> events, Long candidateId) {
        return events.stream().map(e -> new TimelineItem(e.getFromStage(), e.getToStage(), e.getToStage().label(), e.getNote(),
                e.getCreatedAt(), e.getActorId() != null && !e.getActorId().equals(candidateId))).toList();
    }

    public static InterviewBrief brief(Interview i) {
        return new InterviewBrief(i.getId(), i.getTitle(), i.getScheduledAt(), i.getDurationMinutes(), i.getMode().name(),
                i.getLocation(), i.getStatus().name());
    }
}
