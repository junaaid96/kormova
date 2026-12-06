package dev.kormova.messaging;

import dev.kormova.messaging.MessageService.*;
import dev.kormova.security.CurrentUser;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/messages")
@Tag(name = "Messaging")
public class MessageController {
    private final MessageService messages;

    public MessageController(MessageService messages) {
        this.messages = messages;
    }

    @GetMapping
    List<ThreadSummary> threads(@RequestParam(required = false) Long include, Authentication auth) {
        return messages.threads(CurrentUser.require(auth), include);
    }

    @GetMapping("/{applicationId}")
    List<MessageView> thread(@PathVariable Long applicationId, Authentication auth) {
        return messages.thread(CurrentUser.require(auth), applicationId);
    }

    @PostMapping("/{applicationId}")
    @ResponseStatus(HttpStatus.CREATED)
    MessageView send(@PathVariable Long applicationId, @Valid @RequestBody SendRequest req, Authentication auth) {
        return messages.send(CurrentUser.require(auth), applicationId, req);
    }
}
