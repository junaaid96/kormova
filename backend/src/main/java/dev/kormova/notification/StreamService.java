package dev.kormova.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Server-Sent Events hub: real-time notifications, chat messages and pipeline updates per signed-in user. */
@Service
public class StreamService {
    private static final Logger log = LoggerFactory.getLogger(StreamService.class);
    private final Map<Long, List<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(Long userId) {
        var emitter = new SseEmitter(Duration.ofMinutes(30).toMillis());
        emitters.computeIfAbsent(userId, k -> new CopyOnWriteArrayList<>()).add(emitter);
        Runnable remove = () -> emitters.getOrDefault(userId, List.of()).remove(emitter);
        emitter.onCompletion(remove);
        emitter.onTimeout(remove);
        emitter.onError(e -> remove.run());
        send(emitter, "ready", Map.of("ok", true));
        return emitter;
    }

    public void push(Long userId, String event, Object payload) {
        var list = emitters.get(userId);
        if (list == null) return;
        list.forEach(e -> {
            if (!send(e, event, payload)) list.remove(e);
        });
    }

    public int connectedUsers() {
        return (int) emitters.values().stream().filter(l -> !l.isEmpty()).count();
    }

    @Scheduled(fixedRate = 25_000)
    void heartbeat() {
        emitters.forEach((userId, list) -> list.forEach(e -> {
            if (!send(e, "ping", Map.of())) list.remove(e);
        }));
    }

    private boolean send(SseEmitter emitter, String event, Object payload) {
        try {
            emitter.send(SseEmitter.event().name(event).data(payload));
            return true;
        } catch (IOException | IllegalStateException ex) {
            log.debug("SSE send failed: {}", ex.getMessage());
            return false;
        }
    }
}
