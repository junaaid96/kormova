package dev.kormova.notification;

import dev.kormova.notification.NotificationService.Feed;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@Tag(name = "Notifications & live stream")
public class NotificationController {
    private final NotificationService notifications;
    private final StreamService stream;

    public NotificationController(NotificationService notifications, StreamService stream) {
        this.notifications = notifications;
        this.stream = stream;
    }

    @GetMapping("/api/notifications")
    Feed feed(Authentication auth) {
        return notifications.feed(CurrentUser.require(auth));
    }

    @PostMapping("/api/notifications/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void readAll(Authentication auth) {
        notifications.markAllRead(CurrentUser.require(auth));
    }

    @PostMapping("/api/notifications/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void read(@PathVariable Long id, Authentication auth) {
        notifications.markRead(CurrentUser.require(auth), id);
    }

    @GetMapping(value = "/api/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Server-Sent Events: notification, message and pipeline events (token via ?access_token=)")
    SseEmitter stream(Authentication auth) {
        return stream.subscribe(CurrentUser.require(auth));
    }
}
