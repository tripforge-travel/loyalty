package travel.tripforge.loyalty.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;

@Entity
@Table(name = "loyalty_account")
public class LoyaltyAccount {

    @Id
    @Column(name = "customer_id")
    private String customerId;

    @Column(name = "points_balance", nullable = false)
    private long pointsBalance;

    /** Points earned less points reversed; redemptions do not lower it. Decides the tier. */
    @Column(name = "lifetime_points", nullable = false)
    private long lifetimePoints;

    @Column(nullable = false)
    private String tier;

    @Version
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected LoyaltyAccount() {
    }

    public LoyaltyAccount(String customerId, String tier, Instant now) {
        this.customerId = customerId;
        this.tier = tier;
        this.createdAt = now;
        this.updatedAt = now;
    }

    public String getCustomerId() {
        return customerId;
    }

    public long getPointsBalance() {
        return pointsBalance;
    }

    public long getLifetimePoints() {
        return lifetimePoints;
    }

    public String getTier() {
        return tier;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    void apply(long balanceDelta, long lifetimeDelta, String newTier, Instant now) {
        this.pointsBalance += balanceDelta;
        this.lifetimePoints += lifetimeDelta;
        this.tier = newTier;
        this.updatedAt = now;
    }
}
