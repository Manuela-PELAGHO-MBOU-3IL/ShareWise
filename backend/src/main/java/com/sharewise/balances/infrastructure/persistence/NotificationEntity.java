package com.sharewise.balances.infrastructure.persistence;

import com.sharewise.balances.domain.NotificationType;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** A message for one member of a group. It only stores facts (type, other member, amount): the text is built by the screen. */
@Entity
@Table(name = "notifications")
public class NotificationEntity {
    @Id private String id;
    @Column(name = "group_id", nullable = false) private String groupId;
    @Column(name = "recipient_id", nullable = false) private String recipientId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32) private NotificationType type;
    @Column(name = "other_id") private String otherId;
    @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(nullable = false) private boolean seen;

    protected NotificationEntity() {}

    public NotificationEntity(String groupId, String recipientId, NotificationType type, String otherId, BigDecimal amount) {
        this.id = UUID.randomUUID().toString();
        this.groupId = groupId;
        this.recipientId = recipientId;
        this.type = type;
        this.otherId = otherId;
        this.amount = amount;
        this.createdAt = Instant.now();
        this.seen = false;
    }

    public String getId() { return id; }
    public String getGroupId() { return groupId; }
    public String getRecipientId() { return recipientId; }
    public NotificationType getType() { return type; }
    public String getOtherId() { return otherId; }
    public BigDecimal getAmount() { return amount; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isSeen() { return seen; }
    public void markSeen() { this.seen = true; }
}
