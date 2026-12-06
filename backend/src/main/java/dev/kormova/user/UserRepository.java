package dev.kormova.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    List<User> findByCompanyId(Long companyId);

    long countByRole(Role role);

    @Query("""
            select u from User u where (:role is null or u.role = :role)
            and (:q is null or lower(u.fullName) like lower(concat('%', cast(:q as string), '%'))
                 or lower(u.email) like lower(concat('%', cast(:q as string), '%')))
            order by u.createdAt desc
            """)
    Page<User> search(Role role, String q, Pageable pageable);
}
