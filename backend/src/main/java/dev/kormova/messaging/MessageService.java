package dev.kormova.messaging;

import dev.kormova.application.Application;
import dev.kormova.application.ApplicationAccess;
import dev.kormova.application.ApplicationEvents.MessageSent;
import dev.kormova.application.ApplicationRepository;
import dev.kormova.notification.StreamService;
import dev.kormova.user.Role;
import dev.kormova.user.UserRepository;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;

/** Candidate ↔ hiring-team chat, one thread per application, delivered live over SSE. */
@Service
public class MessageService {
    private final MessageRepository messages;
    private final ApplicationRepository applications;
    private final ApplicationAccess access;
    private final UserRepository users;
    private final StreamService stream;
    private final ApplicationEventPublisher events;

    public MessageService(MessageRepository messages, ApplicationRepository applications, ApplicationAccess access,
                          UserRepository users, StreamService stream, ApplicationEventPublisher events) {
        this.messages = messages;
        this.applications = applications;
        this.access = access;
        this.users = users;
        this.stream = stream;
        this.events = events;
    }

    public record SendRequest(@NotBlank @Size(max = 4000) String body) {
    }

    public record MessageView(Long id, Long applicationId, Long senderId, String senderName, boolean mine, String body,
                              Instant createdAt, boolean read) {
    }

    public record ThreadSummary(Long applicationId, String jobTitle, String companyName, String brandColor,
                                String counterpartName, String counterpartColor, String lastMessage, Instant lastAt,
                                long unread, String stage) {
    }

    @Transactional(readOnly = true)
    /** Conversations that have messages, plus {@code include} (an application the user wants to start talking about). */
    public List<ThreadSummary> threads(Long userId, Long include) {
        var user = access.user(userId);
        List<Application> apps = user.getRole() == Role.CANDIDATE ? applications.findForCandidate(userId)
                : user.getCompany() == null ? List.of() : applications.findForCompany(user.getCompany().getId());
        return apps.stream().map(a -> {
            var last = messages.findFirstByApplicationIdOrderByCreatedAtDesc(a.getId()).orElse(null);
            if (last == null && !a.getId().equals(include)) return null;
            var candidate = a.getCandidate();
            var company = a.getJob().getCompany();
            var isCandidate = user.getRole() == Role.CANDIDATE;
            return new ThreadSummary(a.getId(), a.getJob().getTitle(), company.getName(), company.getBrandColor(),
                    isCandidate ? company.getName() : candidate.getFullName(),
                    isCandidate ? company.getBrandColor() : candidate.getAvatarColor(),
                    last == null ? null : last.getBody().length() > 120 ? last.getBody().substring(0, 117) + "..." : last.getBody(),
                    last == null ? a.getCreatedAt() : last.getCreatedAt(),
                    messages.countUnread(a.getId(), userId), a.getStage().label());
        }).filter(java.util.Objects::nonNull).sorted(Comparator.comparing(ThreadSummary::lastAt).reversed()).toList();
    }

    @Transactional
    public List<MessageView> thread(Long userId, Long applicationId) {
        access.participant(userId, applicationId);
        messages.markRead(applicationId, userId, Instant.now());
        return messages.findByApplicationIdOrderByCreatedAtAsc(applicationId).stream().map(m -> view(m, userId)).toList();
    }

    @Transactional
    public MessageView send(Long userId, Long applicationId, SendRequest req) {
        var app = access.participant(userId, applicationId);
        var m = new Message();
        m.setApplicationId(applicationId);
        m.setSenderId(userId);
        m.setBody(req.body().trim());
        messages.save(m);
        var view = view(m, userId);
        // live delivery to everyone on the thread except the sender
        recipients(app, userId).forEach(id -> stream.push(id, "message", view(m, id)));
        events.publishEvent(new MessageSent(m.getId()));
        return view;
    }

    public List<Long> recipients(Application app, Long senderId) {
        var team = users.findByCompanyId(app.getJob().getCompany().getId()).stream().map(dev.kormova.user.User::getId);
        return java.util.stream.Stream.concat(team, java.util.stream.Stream.of(app.getCandidate().getId()))
                .filter(id -> !id.equals(senderId)).distinct().toList();
    }

    private MessageView view(Message m, Long viewerId) {
        var sender = users.findById(m.getSenderId()).map(dev.kormova.user.User::getFullName).orElse("Someone");
        return new MessageView(m.getId(), m.getApplicationId(), m.getSenderId(), sender, m.getSenderId().equals(viewerId),
                m.getBody(), m.getCreatedAt(), m.getReadAt() != null);
    }
}
