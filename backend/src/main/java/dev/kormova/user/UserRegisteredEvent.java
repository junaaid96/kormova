package dev.kormova.user;

public record UserRegisteredEvent(Long userId, Role role) {
}
