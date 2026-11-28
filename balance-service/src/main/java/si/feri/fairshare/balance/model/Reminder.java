package si.feri.fairshare.balance.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/** Opomnik: upnik (fromUser) opomni dolžnika (toUser), naj vrne dolg. */
@Entity
@Table(name = "reminders", indexes = @Index(name = "idx_reminders_to_user", columnList = "to_user"))
public class Reminder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "group_id", nullable = false)
    private String groupId;

    /** Kdo pošlje opomnik (upnik). */
    @Column(name = "from_user", nullable = false)
    private String fromUser;

    /** Komu je opomnik namenjen (dolžnik). */
    @Column(name = "to_user", nullable = false)
    private String toUser;

    /** Znesek dolga v trenutku, ko je bil opomnik poslan. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private String message;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected Reminder() {
        // potrebuje JPA
    }

    public Reminder(String groupId, String fromUser, String toUser, BigDecimal amount, String message) {
        this.groupId = groupId;
        this.fromUser = fromUser;
        this.toUser = toUser;
        this.amount = amount;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public String getGroupId() {
        return groupId;
    }

    public String getFromUser() {
        return fromUser;
    }

    public String getToUser() {
        return toUser;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getMessage() {
        return message;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
