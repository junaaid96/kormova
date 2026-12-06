package dev.kormova.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {
    List<Message> findByApplicationIdOrderByCreatedAtAsc(Long applicationId);

    Optional<Message> findFirstByApplicationIdOrderByCreatedAtDesc(Long applicationId);

    @Query("select count(m) from Message m where m.applicationId = :applicationId and m.senderId <> :userId and m.readAt is null")
    long countUnread(Long applicationId, Long userId);

    @Query("select m.applicationId as applicationId, count(m) as total from Message m where m.applicationId in :ids and m.senderId <> :userId and m.readAt is null group by m.applicationId")
    List<UnreadCount> unreadByApplication(Collection<Long> ids, Long userId);

    @Modifying
    @Query("update Message m set m.readAt = :now where m.applicationId = :applicationId and m.senderId <> :userId and m.readAt is null")
    int markRead(Long applicationId, Long userId, Instant now);

    interface UnreadCount {
        Long getApplicationId();

        long getTotal();
    }
}
