package travel.tripforge.loyalty.events;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;

/** The fields of {@code booking.confirmed} / {@code booking.cancelled} that loyalty uses. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookingEvent(
        String bookingId,
        String customerId,
        @JsonAlias({"total", "amount"}) BigDecimal totalAmount,
        String currency) {
}
