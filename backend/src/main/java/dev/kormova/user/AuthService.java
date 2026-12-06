package dev.kormova.user;

import dev.kormova.common.ApiException;
import dev.kormova.common.Slugs;
import dev.kormova.company.Company;
import dev.kormova.company.CompanyRepository;
import dev.kormova.profile.CandidateProfile;
import dev.kormova.profile.CandidateProfileRepository;
import dev.kormova.security.TokenService;
import dev.kormova.user.AuthDtos.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class AuthService {
    private static final List<String> AVATAR_COLORS = List.of("#6366f1", "#0ea5e9", "#10b981", "#f59e0b", "#ef4444", "#8b5cf6", "#ec4899", "#14b8a6");

    private final UserRepository users;
    private final CompanyRepository companies;
    private final CandidateProfileRepository profiles;
    private final PasswordEncoder encoder;
    private final TokenService tokens;
    private final ApplicationEventPublisher events;

    public AuthService(UserRepository users, CompanyRepository companies, CandidateProfileRepository profiles,
                       PasswordEncoder encoder, TokenService tokens, ApplicationEventPublisher events) {
        this.users = users;
        this.companies = companies;
        this.profiles = profiles;
        this.encoder = encoder;
        this.tokens = tokens;
        this.events = events;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (req.role() == Role.ADMIN) throw ApiException.forbidden("Admin accounts cannot be self-registered");
        if (users.existsByEmailIgnoreCase(req.email())) throw ApiException.conflict("An account with this email already exists");
        var user = new User();
        user.setEmail(req.email().trim().toLowerCase());
        user.setFullName(req.fullName().trim());
        user.setPasswordHash(encoder.encode(req.password()));
        user.setRole(req.role());
        user.setAvatarColor(AVATAR_COLORS.get(Math.floorMod(req.email().hashCode(), AVATAR_COLORS.size())));
        if (req.role() == Role.EMPLOYER) {
            var name = req.companyName() == null || req.companyName().isBlank() ? req.fullName() + "'s company" : req.companyName().trim();
            user.setCompany(createCompany(name));
        }
        users.save(user);
        if (req.role() == Role.CANDIDATE) {
            var profile = new CandidateProfile();
            profile.setUser(user);
            profiles.save(profile);
        }
        events.publishEvent(new UserRegisteredEvent(user.getId(), user.getRole()));
        return new AuthResponse(tokens.issue(user), UserView.of(user));
    }

    private Company createCompany(String name) {
        var company = new Company();
        company.setName(name);
        var base = Slugs.of(name);
        var slug = base;
        for (int i = 2; companies.existsBySlug(slug); i++) slug = base + "-" + i;
        company.setSlug(slug);
        company.setIndustry("Technology");
        return companies.save(company);
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        var user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("bad credentials"));
        if (!user.isActive()) throw ApiException.forbidden("This account has been suspended");
        user.setLastLoginAt(Instant.now());
        return new AuthResponse(tokens.issue(user), UserView.of(user));
    }

    @Transactional(readOnly = true)
    public UserView me(Long userId) {
        return UserView.of(require(userId));
    }

    @Transactional
    public UserView update(Long userId, UpdateAccountRequest req) {
        var user = require(userId);
        user.setFullName(req.fullName().trim());
        user.setHeadline(req.headline());
        user.setLocation(req.location());
        user.setPhone(req.phone());
        return UserView.of(user);
    }

    User require(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }
}
