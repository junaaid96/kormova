package dev.kormova.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() {
    }

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
    }

    public record RegisterRequest(
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Email @Size(max = 160) String email,
            @NotBlank @Size(min = 8, max = 100)
            @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).+$", message = "must contain a letter and a number") String password,
            @NotNull Role role,
            @Size(max = 160) String companyName) {
    }

    public record UserView(Long id, String email, String fullName, Role role, String headline, String location,
                           String avatarColor, Long companyId, String companyName, String companySlug) {
        public static UserView of(User u) {
            var c = u.getCompany();
            return new UserView(u.getId(), u.getEmail(), u.getFullName(), u.getRole(), u.getHeadline(), u.getLocation(),
                    u.getAvatarColor(), c == null ? null : c.getId(), c == null ? null : c.getName(), c == null ? null : c.getSlug());
        }
    }

    public record AuthResponse(String token, UserView user) {
    }

    public record UpdateAccountRequest(@NotBlank @Size(max = 120) String fullName, @Size(max = 160) String headline,
                                       @Size(max = 120) String location, @Size(max = 40) String phone) {
    }
}
