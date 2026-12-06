package dev.kormova.profile;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CandidateProfileRepository extends JpaRepository<CandidateProfile, Long> {

    /** Profile with its user eagerly loaded, safe to use outside a transaction (e.g. while waiting on an LLM). */
    @EntityGraph(attributePaths = "user")
    Optional<CandidateProfile> findWithUserById(Long userId);
}
