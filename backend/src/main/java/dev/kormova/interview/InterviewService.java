package dev.kormova.interview;

import dev.kormova.application.ApplicationAccess;
import dev.kormova.application.ApplicationEvents.InterviewScheduled;
import dev.kormova.application.ApplicationService;
import dev.kormova.common.ApiException;
import jakarta.validation.constraints.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class InterviewService {
    private final InterviewRepository interviews;
    private final ApplicationAccess access;
    private final ApplicationService applications;
    private final ApplicationEventPublisher events;

    public InterviewService(InterviewRepository interviews, ApplicationAccess access, ApplicationService applications,
                            ApplicationEventPublisher events) {
        this.interviews = interviews;
        this.access = access;
        this.applications = applications;
        this.events = events;
    }

    public record ScheduleRequest(@NotNull Long applicationId, @NotBlank @Size(max = 140) String title,
                                  @NotNull @Future Instant scheduledAt, @Min(15) @Max(480) int durationMinutes,
                                  @NotNull Interview.Mode mode, @Size(max = 240) String location, @Size(max = 2000) String notes) {
    }

    public record StatusRequest(@NotNull Interview.Status status) {
    }

    public record InterviewView(Long id, Long applicationId, String title, Instant scheduledAt, int durationMinutes,
                                Interview.Mode mode, String location, String notes, Interview.Status status,
                                String candidateName, String jobTitle, String jobSlug, String companyName, String brandColor) {
        static InterviewView of(Interview i) {
            var a = i.getApplication();
            return new InterviewView(i.getId(), a.getId(), i.getTitle(), i.getScheduledAt(), i.getDurationMinutes(), i.getMode(),
                    i.getLocation(), i.getNotes(), i.getStatus(), a.getCandidate().getFullName(), a.getJob().getTitle(),
                    a.getJob().getSlug(), a.getJob().getCompany().getName(), a.getJob().getCompany().getBrandColor());
        }
    }

    @Transactional
    public InterviewView schedule(Long employerId, ScheduleRequest req) {
        var app = access.forEmployer(employerId, req.applicationId());
        if (!app.getStage().isActive()) throw ApiException.conflict("This application is closed");
        var i = new Interview();
        i.setApplication(app);
        i.setTitle(req.title());
        i.setScheduledAt(req.scheduledAt());
        i.setDurationMinutes(req.durationMinutes());
        i.setMode(req.mode());
        i.setLocation(req.location());
        i.setNotes(req.notes());
        i.setCreatedBy(employerId);
        interviews.save(i);
        applications.ensureInterviewStage(app, employerId);
        events.publishEvent(new InterviewScheduled(i.getId()));
        return InterviewView.of(i);
    }

    @Transactional
    public InterviewView setStatus(Long employerId, Long interviewId, Interview.Status status) {
        var i = interviews.findDetailed(interviewId).orElseThrow(() -> ApiException.notFound("Interview"));
        access.forEmployer(employerId, i.getApplication().getId());
        i.setStatus(status);
        return InterviewView.of(i);
    }

    @Transactional(readOnly = true)
    public List<InterviewView> forCandidate(Long candidateId) {
        return interviews.findForCandidate(candidateId).stream().map(InterviewView::of).toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewView> forEmployer(Long employerId) {
        var user = access.user(employerId);
        if (user.getCompany() == null) return List.of();
        return interviews.findForCompany(user.getCompany().getId()).stream().map(InterviewView::of).toList();
    }

    /** RFC 5545 calendar file so either side can add the interview to Google/Outlook/Apple Calendar. */
    @Transactional(readOnly = true)
    public String ics(Long userId, Long interviewId) {
        var i = interviews.findDetailed(interviewId).orElseThrow(() -> ApiException.notFound("Interview"));
        access.participant(userId, i.getApplication().getId());
        var fmt = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);
        var job = i.getApplication().getJob();
        var summary = i.getTitle() + " - " + job.getTitle() + " at " + job.getCompany().getName();
        var description = "Interview for " + job.getTitle() + " with " + i.getApplication().getCandidate().getFullName()
                + (i.getNotes() == null ? "" : "\\n" + i.getNotes());
        return String.join("\r\n",
                "BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Kormova//Interviews//EN", "CALSCALE:GREGORIAN", "METHOD:PUBLISH",
                "BEGIN:VEVENT",
                "UID:interview-" + i.getId() + "@kormova.dev",
                "DTSTAMP:" + fmt.format(Instant.now()),
                "DTSTART:" + fmt.format(i.getScheduledAt()),
                "DTEND:" + fmt.format(i.getScheduledAt().plusSeconds(i.getDurationMinutes() * 60L)),
                "SUMMARY:" + escape(summary),
                "DESCRIPTION:" + escape(description),
                "LOCATION:" + escape(i.getLocation() == null ? i.getMode().name() : i.getLocation()),
                "STATUS:" + (i.getStatus() == Interview.Status.CANCELLED ? "CANCELLED" : "CONFIRMED"),
                "END:VEVENT", "END:VCALENDAR", "");
    }

    static String escape(String s) {
        return s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n").replace("\\\\n", "\\n");
    }
}
