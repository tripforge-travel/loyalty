package travel.tripforge.loyalty.account;

import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import travel.tripforge.loyalty.tier.Tiers;

/** Opens an account in its own transaction, so a concurrent first earn cannot poison the caller's. */
@Component
class AccountCreator {

    private final LoyaltyAccountRepository accounts;
    private final Tiers tiers;
    private final Clock clock;

    AccountCreator(LoyaltyAccountRepository accounts, Tiers tiers, Clock clock) {
        this.accounts = accounts;
        this.tiers = tiers;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void create(String customerId) {
        accounts.saveAndFlush(new LoyaltyAccount(customerId, tiers.base().name(), clock.instant()));
    }
}
