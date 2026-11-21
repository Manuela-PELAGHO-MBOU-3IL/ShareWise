package com.sharewise.balances.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<NotificationEntity, String> {
    List<NotificationEntity> findTop50ByGroupIdAndRecipientIdOrderByCreatedAtDesc(String groupId, String recipientId);
    List<NotificationEntity> findByGroupIdAndRecipientIdAndSeenFalse(String groupId, String recipientId);
}
