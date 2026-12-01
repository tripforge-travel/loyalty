package travel.tripforge.loyalty.web;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import travel.tripforge.loyalty.account.AccountView;
import travel.tripforge.loyalty.account.LoyaltyService;
import travel.tripforge.loyalty.tier.TierView;

@RestController
public class AccountController {

    private final LoyaltyService loyalty;

    public AccountController(LoyaltyService loyalty) {
        this.loyalty = loyalty;
    }

    @GetMapping("/accounts/{customerId}")
    public AccountView account(@PathVariable String customerId) {
        return loyalty.account(customerId);
    }

    @PostMapping("/accounts/{customerId}/earn")
    public AccountView earn(@PathVariable String customerId, @Valid @RequestBody EarnRequest request) {
        long points = request.points() != null ? request.points() : loyalty.pointsFor(request.amount());
        return loyalty.earn(customerId, points, request.bookingId(), request.reference(), request.description());
    }

    @PostMapping("/accounts/{customerId}/redeem")
    public AccountView redeem(@PathVariable String customerId, @Valid @RequestBody RedeemRequest request) {
        return loyalty.redeem(customerId, request.points(), request.reference(), request.description());
    }

    /** The customer's tier and its discount, for pricing. */
    @GetMapping("/tiers/{customerId}")
    public TierView tier(@PathVariable String customerId) {
        return loyalty.tier(customerId);
    }
}
