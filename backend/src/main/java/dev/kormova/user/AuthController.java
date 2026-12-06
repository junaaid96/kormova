package dev.kormova.user;

import dev.kormova.security.CurrentUser;
import dev.kormova.user.AuthDtos.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) {
        this.auth = auth;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        return auth.register(req);
    }

    @PostMapping("/login")
    AuthResponse login(@Valid @RequestBody LoginRequest req) {
        return auth.login(req);
    }

    @GetMapping("/me")
    UserView me(Authentication authentication) {
        return auth.me(CurrentUser.require(authentication));
    }

    @PutMapping("/me")
    UserView update(Authentication authentication, @Valid @RequestBody UpdateAccountRequest req) {
        return auth.update(CurrentUser.require(authentication), req);
    }
}
