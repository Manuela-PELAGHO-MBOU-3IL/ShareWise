package com.sharewise.balances.application;

import com.sharewise.balances.domain.NotificationType;
import com.sharewise.balances.infrastructure.persistence.NotificationEntity;
import com.sharewise.balances.infrastructure.persistence.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * In-app notifications of the Balances module.
 * A notification is saved in the same transaction as the action that causes it, so it exists if and only if the action succeeded.
 */
@Service
public class NotificationService {
    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    public void send(String groupId, String recipientId, NotificationType type, String otherId, BigDecimal amount) {
        if (groupId == null || groupId.isBlank() || recipientId == null || recipientId.isBlank()) return;
        notifications.save(new NotificationEntity(groupId, recipientId, type, otherId, amount));
    }

    // The 50 most recent notifications of a member in a group, newest first.
    @Transactional(readOnly = true)
    public List<NotificationEntity> list(String groupId, String recipientId) {
        return notifications.findTop50ByGroupIdAndRecipientIdOrderByCreatedAtDesc(groupId, recipientId);
    }

    @Transactional
    public void markRead(String groupId, String recipientId, String notificationId) {
        NotificationEntity n = notifications.findById(notificationId)
                .filter(found -> found.getGroupId().equals(groupId) && found.getRecipientId().equals(recipientId))
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));
        n.markSeen();
    }

    @Transactional
    public int markAllRead(String groupId, String recipientId) {
        List<NotificationEntity> unread = notifications.findByGroupIdAndRecipientIdAndSeenFalse(groupId, recipientId);
        unread.forEach(NotificationEntity::markSeen);
        return unread.size();
    }
}
