package travel.tripforge.loyalty.account;

import java.time.Instant;
import java.util.List;

/** GET /accounts/{customerId}. */
public record AccountView(
        String customerId,
        long pointsBalance,
        long lifetimePoints,
        String tier,
        String nextTier,
        Long pointsToNextTier,
        List<TransactionView> recentTransactions) {

    public record TransactionView(TransactionType type, long points, long balanceAfter, String bookingId,
                                  String reference, String description, Instant createdAt) {

        static TransactionView of(PointsTransaction t) {
            return new TransactionView(t.getType(), t.getPoints(), t.getBalanceAfter(), t.getBookingId(),
                    t.getReference(), t.getDescription(), t.getCreatedAt());
        }
    }
}
