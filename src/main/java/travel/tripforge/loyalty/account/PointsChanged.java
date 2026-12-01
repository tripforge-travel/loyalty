package travel.tripforge.loyalty.account;

import java.time.Instant;

/**
 * The payload of {@code loyalty.points-changed}, published after the change is committed.
 * {@code delta} is signed; {@code reason} is EARN, REDEEM or REVERSAL.
 */
public record PointsChanged(
        String eventId,
        String customerId,
        TransactionType reason,
        long delta,
        long balance,
        long lifetimePoints,
        String tier,
        String previousTier,
        String bookingId,
        String reference,
        Instant occurredAt) {
}
