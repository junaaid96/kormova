package dev.kormova.notification;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NotificationService {
    private final NotificationRepository repo;
    private final StreamService stream;

    public NotificationService(NotificationRepository repo, StreamService stream) {
        this.repo = repo;
        this.stream = stream;
    }

    public record NotificationView(Long id, String type, String title, String body, String link, boolean read, Instant createdAt) {
        static NotificationView of(Notification n) {
            return new NotificationView(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLink(), n.isRead(), n.getCreatedAt());
        }
    }

    public record Feed(List<NotificationView> items, long unread) {
    }

    /** Persists a notification and pushes it live; runs in its own transaction so it is safe from event listeners. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void notify(Long userId, String type, String title, String body, String link) {
        var n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title.length() > 200 ? title.substring(0, 200) : title);
        n.setBody(body == null || body.length() <= 500 ? body : body.substring(0, 497) + "...");
        n.setLink(link);
        repo.save(n);
        stream.push(userId, "notification", NotificationView.of(n));
    }

    @Transactional(readOnly = true)
    public Feed feed(Long userId) {
        var items = repo.findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(0, 40)).stream().map(NotificationView::of).toList();
        return new Feed(items, repo.countByUserIdAndReadFalse(userId));
    }

    @Transactional
    public void markAllRead(Long userId) {
        repo.markAllRead(userId);
    }

    @Transactional
    public void markRead(Long userId, Long id) {
        repo.findById(id).filter(n -> n.getUserId().equals(userId)).ifPresent(n -> n.setRead(true));
    }
}
