package travel.tripforge.loyalty.account;

public class InsufficientPointsException extends RuntimeException {

    public InsufficientPointsException(String customerId, long balance, long requested) {
        super("Customer " + customerId + " has " + balance + " points; cannot redeem " + requested);
    }
}
