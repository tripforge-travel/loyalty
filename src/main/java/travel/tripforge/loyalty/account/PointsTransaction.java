package travel.tripforge.loyalty.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

/** One movement of points. {@code reference} is unique: the same earn or redeem is applied once. */
@Entity
@Table(name = "points_transaction")
public class PointsTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", nullable = false)
    private String customerId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransactionType type;

    /** Signed: positive for EARN, negative for REDEEM and REVERSAL. */
    @Column(nullable = false)
    private long points;

    @Column(name = "balance_after", nullable = false)
    private long balanceAfter;

    @Column(name = "booking_id")
    private String bookingId;

    @Column(nullable = false)
    private String reference;

    private String description;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected PointsTransaction() {
    }

    public PointsTransaction(String customerId, TransactionType type, long points, long balanceAfter,
                             String bookingId, String reference, String description, Instant createdAt) {
        this.customerId = customerId;
        this.type = type;
        this.points = points;
        this.balanceAfter = balanceAfter;
        this.bookingId = bookingId;
        this.reference = reference;
        this.description = description;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getCustomerId() {
        return customerId;
    }

    public TransactionType getType() {
        return type;
    }

    public long getPoints() {
        return points;
    }

    public long getBalanceAfter() {
        return balanceAfter;
    }

    public String getBookingId() {
        return bookingId;
    }

    public String getReference() {
        return reference;
    }

    public String getDescription() {
        return description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
