package travel.tripforge.loyalty.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import travel.tripforge.loyalty.config.ClockConfig;
import travel.tripforge.loyalty.tier.TierProperties;
import travel.tripforge.loyalty.tier.Tiers;

/** Against H2 with the real Flyway migrations and the tiers from application.yaml. */
@DataJpaTest
@RecordApplicationEvents
@EnableConfigurationProperties(TierProperties.class)
@Import({LoyaltyService.class, AccountCreator.class, Tiers.class, ClockConfig.class})
class LoyaltyServiceTest {

    @Autowired
    LoyaltyService loyalty;

    @Autowired
    ApplicationEvents events;

    // AccountCreator commits in its own transaction, so each test uses its own customer
    private final String customer = "cust-" + UUID.randomUUID();

    private List<PointsChanged> published() {
        return events.stream(PointsChanged.class).toList();
    }

    @Test
    void earnOpensTheAccountAndPublishes() {
        AccountView view = loyalty.earn(customer, 1200, "b-1", LoyaltyService.earnReference("b-1"), "Booking b-1");

        assertThat(view.pointsBalance()).isEqualTo(1200);
        assertThat(view.lifetimePoints()).isEqualTo(1200);
        assertThat(view.tier()).isEqualTo("BLUE");
        assertThat(view.nextTier()).isEqualTo("SILVER");
        assertThat(view.pointsToNextTier()).isEqualTo(8800);
        assertThat(view.recentTransactions()).singleElement()
                .satisfies(t -> assertThat(t.type()).isEqualTo(TransactionType.EARN));
        assertThat(published()).singleElement().satisfies(e -> {
            assertThat(e.delta()).isEqualTo(1200);
            assertThat(e.balance()).isEqualTo(1200);
            assertThat(e.reason()).isEqualTo(TransactionType.EARN);
            assertThat(e.bookingId()).isEqualTo("b-1");
        });
    }

    @Test
    void theSameEarnIsAppliedOnce() {
        String ref = LoyaltyService.earnReference("b-2");
        loyalty.earn(customer, 500, "b-2", ref, null);
        AccountView again = loyalty.earn(customer, 500, "b-2", ref, null);

        assertThat(again.pointsBalance()).isEqualTo(500);
        assertThat(published()).hasSize(1);
    }

    @Test
    void crossingAThresholdChangesTheTier() {
        loyalty.earn(customer, 9_000, null, null, null);
        AccountView view = loyalty.earn(customer, 1_000, null, null, null);

        assertThat(view.tier()).isEqualTo("SILVER");
        assertThat(loyalty.tier(customer).discountPercent()).isEqualByComparingTo("2");
        assertThat(published().get(1).previousTier()).isEqualTo("BLUE");
        assertThat(published().get(1).tier()).isEqualTo("SILVER");
    }

    @Test
    void redeemSpendsPointsButKeepsTheTier() {
        loyalty.earn(customer, 12_000, null, null, null);
        AccountView view = loyalty.redeem(customer, 11_000, "r-1", "Upgrade");

        assertThat(view.pointsBalance()).isEqualTo(1_000);
        assertThat(view.lifetimePoints()).isEqualTo(12_000);
        assertThat(view.tier()).isEqualTo("SILVER");
        assertThat(published().get(1).delta()).isEqualTo(-11_000);
    }

    @Test
    void cannotRedeemMoreThanTheBalance() {
        loyalty.earn(customer, 100, null, null, null);

        assertThatThrownBy(() -> loyalty.redeem(customer, 101, null, null))
                .isInstanceOf(InsufficientPointsException.class);
        assertThatThrownBy(() -> loyalty.redeem("cust-nobody-" + UUID.randomUUID(), 1, null, null))
                .isInstanceOf(InsufficientPointsException.class);
    }

    @Test
    void cancellingABookingReversesItsPointsOnce() {
        String booking = "b-" + UUID.randomUUID();
        loyalty.earn(customer, 10_500, booking, LoyaltyService.earnReference(booking), null);

        loyalty.reverseBooking(booking);
        loyalty.reverseBooking(booking);

        AccountView view = loyalty.account(customer);
        assertThat(view.pointsBalance()).isZero();
        assertThat(view.lifetimePoints()).isZero();
        assertThat(view.tier()).isEqualTo("BLUE");
        assertThat(published()).extracting(PointsChanged::reason)
                .containsExactly(TransactionType.EARN, TransactionType.REVERSAL);
    }

    @Test
    void cancellingABookingThatNeverEarnedDoesNothing() {
        loyalty.reverseBooking("b-never-" + UUID.randomUUID());

        assertThat(published()).isEmpty();
    }

    @Test
    void aCustomerWithNoActivityHasAZeroBaseTierAccount() {
        AccountView view = loyalty.account(customer);

        assertThat(view.pointsBalance()).isZero();
        assertThat(view.tier()).isEqualTo("BLUE");
        assertThat(loyalty.tier(customer).discountPercent()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void pointsForAnAmountRoundDown() {
        assertThat(loyalty.pointsFor(new BigDecimal("812.99"))).isEqualTo(812);
        assertThat(loyalty.pointsFor(null)).isZero();
        assertThat(loyalty.pointsFor(new BigDecimal("-5"))).isZero();
    }

    @Test
    void earnMustBePositive() {
        assertThatThrownBy(() -> loyalty.earn(customer, 0, null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
