package travel.tripforge.loyalty.account;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import travel.tripforge.loyalty.tier.TierProperties;
import travel.tripforge.loyalty.tier.TierView;
import travel.tripforge.loyalty.tier.Tiers;

/**
 * Accounts, points and tiers. Every change locks the account row, is recorded as a
 * {@link PointsTransaction} with a unique reference (so a repeated earn, redeem or reversal
 * is applied once), and publishes {@link PointsChanged} once committed.
 */
@Service
public class LoyaltyService {

    private static final Logger log = LoggerFactory.getLogger(LoyaltyService.class);

    private final LoyaltyAccountRepository accounts;
    private final PointsTransactionRepository transactions;
    private final AccountCreator creator;
    private final Tiers tiers;
    private final TierProperties props;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    public LoyaltyService(LoyaltyAccountRepository accounts, PointsTransactionRepository transactions,
                          AccountCreator creator, Tiers tiers, TierProperties props,
                          ApplicationEventPublisher events, Clock clock) {
        this.accounts = accounts;
        this.transactions = transactions;
        this.creator = creator;
        this.tiers = tiers;
        this.props = props;
        this.events = events;
        this.clock = clock;
    }

    public static String earnReference(String bookingId) {
        return "booking:" + bookingId + ":earn";
    }

    public static String reversalReference(String bookingId) {
        return "booking:" + bookingId + ":reversal";
    }

    /** Every customer has an account view; one with no activity shows zero points in the base tier. */
    @Transactional(readOnly = true)
    public AccountView account(String customerId) {
        return accounts.findById(customerId).map(this::view).orElseGet(() -> {
            TierProperties.Tier base = tiers.base();
            Optional<TierProperties.Tier> next = tiers.next(0);
            return new AccountView(customerId, 0, 0, base.name(), next.map(TierProperties.Tier::name).orElse(null),
                    next.map(TierProperties.Tier::minPoints).orElse(null), List.of());
        });
    }

    @Transactional(readOnly = true)
    public TierView tier(String customerId) {
        TierProperties.Tier tier = accounts.findById(customerId)
                .map(a -> tiers.byName(a.getTier()))
                .orElseGet(tiers::base);
        return new TierView(customerId, tier.name(), tier.discountPercent());
    }

    /** Points for a booking total, at the configured earn rate (whole points, rounded down). */
    public long pointsFor(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            return 0;
        }
        return amount.multiply(props.earn().pointsPerCurrencyUnit()).setScale(0, RoundingMode.DOWN).longValueExact();
    }

    @Transactional
    public AccountView earn(String customerId, long points, String bookingId, String reference, String description) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to earn must be positive");
        }
        String ref = referenceOrNew(reference);
        LoyaltyAccount account = lockOrCreate(customerId);
        if (transactions.existsByReference(ref)) {
            log.info("Earn {} already applied for customer {}", ref, customerId);
            return view(account);
        }
        change(account, TransactionType.EARN, points, points, bookingId, ref, description);
        return view(account);
    }

    @Transactional
    public AccountView redeem(String customerId, long points, String reference, String description) {
        if (points <= 0) {
            throw new IllegalArgumentException("Points to redeem must be positive");
        }
        String ref = referenceOrNew(reference);
        LoyaltyAccount account = accounts.findForUpdate(customerId)
                .orElseThrow(() -> new InsufficientPointsException(customerId, 0, points));
        if (transactions.existsByReference(ref)) {
            return view(account);
        }
        if (account.getPointsBalance() < points) {
            throw new InsufficientPointsException(customerId, account.getPointsBalance(), points);
        }
        change(account, TransactionType.REDEEM, -points, 0, null, ref, description);
        return view(account);
    }

    /**
     * Takes back the points a booking earned. A booking that never earned (cancelled before it
     * was confirmed) or was already reversed is left alone. The balance may go below zero if
     * the points were spent in the meantime.
     */
    @Transactional
    public void reverseBooking(String bookingId) {
        Optional<PointsTransaction> earned = transactions.findByReference(earnReference(bookingId));
        if (earned.isEmpty()) {
            log.info("Booking {} earned no points; nothing to reverse", bookingId);
            return;
        }
        PointsTransaction earn = earned.get();
        LoyaltyAccount account = accounts.findForUpdate(earn.getCustomerId()).orElseThrow();
        String ref = reversalReference(bookingId);
        if (transactions.existsByReference(ref)) {
            return;
        }
        change(account, TransactionType.REVERSAL, -earn.getPoints(), -earn.getPoints(), bookingId, ref,
                "Booking " + bookingId + " cancelled");
    }

    private void change(LoyaltyAccount account, TransactionType type, long balanceDelta, long lifetimeDelta,
                        String bookingId, String reference, String description) {
        Instant now = clock.instant();
        String previousTier = account.getTier();
        long lifetime = Math.max(0, account.getLifetimePoints() + lifetimeDelta);
        String newTier = tiers.forPoints(lifetime).name();
        account.apply(balanceDelta, lifetime - account.getLifetimePoints(), newTier, now);
        transactions.save(new PointsTransaction(account.getCustomerId(), type, balanceDelta,
                account.getPointsBalance(), bookingId, reference, description, now));
        events.publishEvent(new PointsChanged(UUID.randomUUID().toString(), account.getCustomerId(), type,
                balanceDelta, account.getPointsBalance(), account.getLifetimePoints(), newTier, previousTier,
                bookingId, reference, now));
        log.info("{} {} points for customer {} ({}): balance {}, tier {}", type, balanceDelta,
                account.getCustomerId(), reference, account.getPointsBalance(), newTier);
    }

    private LoyaltyAccount lockOrCreate(String customerId) {
        Optional<LoyaltyAccount> account = accounts.findForUpdate(customerId);
        if (account.isPresent()) {
            return account.get();
        }
        try {
            creator.create(customerId);
        } catch (DataIntegrityViolationException e) {
            // opened concurrently by another earn: fine, lock that one
        }
        return accounts.findForUpdate(customerId).orElseThrow();
    }

    private AccountView view(LoyaltyAccount a) {
        Optional<TierProperties.Tier> next = tiers.next(a.getLifetimePoints());
        List<AccountView.TransactionView> recent = transactions
                .findByCustomerIdOrderByCreatedAtDescIdDesc(a.getCustomerId(),
                        PageRequest.of(0, Math.max(1, props.recentTransactions())))
                .stream().map(AccountView.TransactionView::of).toList();
        return new AccountView(a.getCustomerId(), a.getPointsBalance(), a.getLifetimePoints(), a.getTier(),
                next.map(TierProperties.Tier::name).orElse(null),
                next.map(t -> t.minPoints() - a.getLifetimePoints()).orElse(null), recent);
    }

    private static String referenceOrNew(String reference) {
        return (reference == null || reference.isBlank()) ? UUID.randomUUID().toString() : reference;
    }
}
