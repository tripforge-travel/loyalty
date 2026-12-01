package travel.tripforge.loyalty.events;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import travel.tripforge.loyalty.account.LoyaltyService;

class BookingEventsListenerTest {

    private final LoyaltyService loyalty = mock(LoyaltyService.class);
    private final BookingEventsListener listener = new BookingEventsListener(new ObjectMapper(), loyalty);

    @Test
    void confirmedBookingEarnsPoints() throws Exception {
        when(loyalty.pointsFor(new BigDecimal("812.40"))).thenReturn(812L);

        listener.onConfirmed("""
                {"bookingId":"b-1","customerId":"cust-1","totalAmount":812.40,"currency":"GBP","items":[]}
                """);

        verify(loyalty).earn("cust-1", 812L, "b-1", "booking:b-1:earn", "Booking b-1");
    }

    @Test
    void aBookingWithNoTotalEarnsNothing() throws Exception {
        when(loyalty.pointsFor(any())).thenReturn(0L);

        listener.onConfirmed("{\"bookingId\":\"b-1\",\"customerId\":\"cust-1\"}");

        verify(loyalty, never()).earn(anyString(), anyLong(), any(), any(), any());
    }

    @Test
    void cancelledBookingReverses() throws Exception {
        listener.onCancelled("{\"bookingId\":\"b-1\",\"customerId\":\"cust-1\",\"reason\":\"declined\"}");

        verify(loyalty).reverseBooking("b-1");
    }
}
