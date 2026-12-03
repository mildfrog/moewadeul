package com.moewadeul.notification.inbox.infrastructure;

import com.moewadeul.notification.inbox.domain.Notification;
import com.moewadeul.notification.inbox.domain.NotificationRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

interface NotificationJpaRepository extends JpaRepository<Notification, Long>, NotificationRepository {
    List<Notification> findByMemberIdOrderByIdDesc(long memberId, Limit limit);

    List<Notification> findByMemberIdAndIdLessThanOrderByIdDesc(long memberId, long cursor, Limit limit);

    @Override
    default List<Notification> findRecent(long memberId, Long cursor, int limit) {
        return cursor == null
                ? findByMemberIdOrderByIdDesc(memberId, Limit.of(limit))
                : findByMemberIdAndIdLessThanOrderByIdDesc(memberId, cursor, Limit.of(limit));
    }

    @Override
    @Query("SELECT n.dedupKey FROM Notification n WHERE n.dedupKey IN :dedupKeys")
    List<String> findExistingDedupKeys(@Param("dedupKeys") Collection<String> dedupKeys);

    @Override
    @Modifying(clearAutomatically = true)
    @Query("UPDATE Notification n SET n.readAt = :now WHERE n.memberId = :memberId AND n.readAt IS NULL")
    int markAllRead(@Param("memberId") long memberId, @Param("now") Instant now);
}
