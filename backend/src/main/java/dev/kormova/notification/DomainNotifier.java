package dev.kormova.notification;

import dev.kormova.alert.JobAlertMatcher;
import dev.kormova.alert.JobAlertRepository;
import dev.kormova.application.ApplicationEvents.*;
import dev.kormova.application.ApplicationRepository;
import dev.kormova.application.ApplicationStage;
import dev.kormova.interview.InterviewRepository;
import dev.kormova.job.JobChangedEvent;
import dev.kormova.job.JobRepository;
import dev.kormova.job.JobStatus;
import dev.kormova.messaging.MessageRepository;
import dev.kormova.messaging.MessageService;
import dev.kormova.user.User;
import dev.kormova.user.UserRepository;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Observer that turns domain events into in-app notifications and live SSE pushes, after the originating
 * transaction commits. Keeps services free of notification concerns (single responsibility).
 */
@Component
public class DomainNotifier {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm 'UTC'").withZone(ZoneId.of("UTC"));

    private final NotificationService notifications;
    private final StreamService stream;
    private final ApplicationRepository applications;
    private final InterviewRepository interviews;
    private final MessageRepository messages;
    private final MessageService messageService;
    private final JobRepository jobs;
    private final JobAlertRepository alerts;
    private final UserRepository users;

    public DomainNotifier(NotificationService notifications, StreamService stream, ApplicationRepository applications,
                          InterviewRepository interviews, MessageRepository messages, MessageService messageService,
                          JobRepository jobs, JobAlertRepository alerts, UserRepository users) {
        this.notifications = notifications;
        this.stream = stream;
        this.applications = applications;
        this.interviews = interviews;
        this.messages = messages;
        this.messageService = messageService;
        this.jobs = jobs;
        this.alerts = alerts;
        this.users = users;
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onSubmitted(Submitted e) {
        applications.findDetailed(e.applicationId()).ifPresent(a -> {
            var team = users.findByCompanyId(a.getJob().getCompany().getId());
            var score = a.getMatchScore() == null ? "" : " (" + a.getMatchScore() + "% match)";
            for (User member : team) {
                notifications.notify(member.getId(), "APPLICATION", "New applicant for " + a.getJob().getTitle(),
                        a.getCandidate().getFullName() + " applied" + score, "/employer/jobs/" + a.getJob().getId() + "/pipeline");
                stream.push(member.getId(), "pipeline", Map.of("jobId", a.getJob().getId(), "applicationId", a.getId()));
            }
        });
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onStageChanged(StageChanged e) {
        applications.findDetailed(e.applicationId()).ifPresent(a -> {
            var job = a.getJob();
            if (e.to() == ApplicationStage.WITHDRAWN) {
                users.findByCompanyId(job.getCompany().getId()).forEach(m -> notifications.notify(m.getId(), "APPLICATION",
                        a.getCandidate().getFullName() + " withdrew", "Application for " + job.getTitle() + " was withdrawn",
                        "/employer/jobs/" + job.getId() + "/pipeline"));
                return;
            }
            var title = switch (e.to()) {
                case SCREENING -> "Your application is being reviewed";
                case INTERVIEW -> "You're invited to interview";
                case OFFER -> "You received an offer!";
                case HIRED -> "Congratulations, you're hired!";
                case REJECTED -> "Update on your application";
                default -> "Your application moved to " + e.to().label();
            };
            var body = e.to() == ApplicationStage.REJECTED
                    ? job.getCompany().getName() + " decided not to move forward for " + job.getTitle() + ". Keep going: new matches are waiting."
                    : job.getTitle() + " at " + job.getCompany().getName();
            notifications.notify(a.getCandidate().getId(), "STAGE", title, body, "/me/applications");
            stream.push(a.getCandidate().getId(), "application", Map.of("applicationId", a.getId(), "stage", e.to().name()));
        });
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onInterview(InterviewScheduled e) {
        interviews.findDetailed(e.interviewId()).ifPresent(i -> {
            var a = i.getApplication();
            notifications.notify(a.getCandidate().getId(), "INTERVIEW", "Interview scheduled: " + a.getJob().getTitle(),
                    i.getTitle() + " on " + WHEN.format(i.getScheduledAt()) + " (" + i.getMode().name().toLowerCase() + ")", "/me/interviews");
        });
    }

    @TransactionalEventListener
    @Transactional(propagation = Propagation.REQUIRES_NEW, readOnly = true)
    public void onMessage(MessageSent e) {
        messages.findById(e.messageId()).ifPresent(m -> applications.findDetailed(m.getApplicationId()).ifPresent(a -> {
            var sender = users.findById(m.getSenderId()).map(User::getFullName).orElse("Someone");
            for (var id : messageService.recipients(a, m.getSenderId())) {
                var isCandidate = id.equals(a.getCandidate().getId());
                notifications.notify(id, "MESSAGE", "New message from " + sender,
                        m.getBody().length() > 140 ? m.getBody().substring(0, 137) + "..." : m.getBody(),
                        (isCandidate ? "/me/messages?thread=" : "/employer/messages?thread=") + a.getId());
            }
        }));
    }

    /** Job alerts and moderation outcomes. */
    @Async
    @TransactionalEventListener(fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onJobChanged(JobChangedEvent e) {
        var job = jobs.findById(e.jobId()).orElse(null);
        if (job == null) return;
        if (e.newlyPublished() && job.getStatus() == JobStatus.PUBLISHED) {
            for (var alert : alerts.findByActiveTrue()) {
                if (!JobAlertMatcher.matches(alert, job)) continue;
                alert.setMatchCount(alert.getMatchCount() + 1);
                alert.setLastMatchedAt(Instant.now());
                notifications.notify(alert.getUserId(), "ALERT", "New match for \"" + alert.getName() + "\"",
                        job.getTitle() + " at " + job.getCompany().getName() + " · " + job.getLocation(), "/jobs/" + job.getSlug());
            }
        }
    }
}
