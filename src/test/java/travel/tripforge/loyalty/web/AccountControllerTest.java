package travel.tripforge.loyalty.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import travel.tripforge.loyalty.account.AccountView;
import travel.tripforge.loyalty.account.InsufficientPointsException;
import travel.tripforge.loyalty.account.LoyaltyService;
import travel.tripforge.loyalty.tier.TierView;

@WebMvcTest(AccountController.class)
class AccountControllerTest {

    @Autowired
    MockMvc mvc;

    @MockBean
    LoyaltyService loyalty;

    private static AccountView view(long balance) {
        return new AccountView("cust-1", balance, balance, "BLUE", "SILVER", 10_000 - balance, List.of());
    }

    @Test
    void getsAnAccount() throws Exception {
        when(loyalty.account("cust-1")).thenReturn(view(250));

        mvc.perform(get("/accounts/cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pointsBalance").value(250))
                .andExpect(jsonPath("$.tier").value("BLUE"));
    }

    @Test
    void earnsByAmount() throws Exception {
        when(loyalty.pointsFor(new BigDecimal("99.90"))).thenReturn(99L);
        when(loyalty.earn(eq("cust-1"), eq(99L), any(), eq("promo-1"), any())).thenReturn(view(99));

        mvc.perform(post("/accounts/cust-1/earn").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":99.90,\"reference\":\"promo-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pointsBalance").value(99));
    }

    @Test
    void redeemBeyondTheBalanceIs409() throws Exception {
        when(loyalty.redeem(eq("cust-1"), anyLong(), any(), any()))
                .thenThrow(new InsufficientPointsException("cust-1", 10, 500));

        mvc.perform(post("/accounts/cust-1/redeem").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\":500}"))
                .andExpect(status().isConflict());
    }

    @Test
    void redeemNeedsPositivePoints() throws Exception {
        mvc.perform(post("/accounts/cust-1/redeem").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"points\":-3}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void answersTierLookups() throws Exception {
        when(loyalty.tier("cust-1")).thenReturn(new TierView("cust-1", "GOLD", new BigDecimal("5")));

        mvc.perform(get("/tiers/cust-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tier").value("GOLD"))
                .andExpect(jsonPath("$.discountPercent").value(5));
        verify(loyalty).tier("cust-1");
    }
}
