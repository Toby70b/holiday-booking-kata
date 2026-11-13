package com.harbourhill.holidays;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

/**
 * Pins today's behaviour: the same confirmed StayLink booking, 14 days before check-in, cancelled once through the
 * website API and once by a BOOKING_CANCELLED message from StayLink. The outcomes currently differ.
 */
class CancellationByWebsiteVersusStayLinkTest extends JourneyTestBase {

    private record Setup(TestCustomer member, String reference) {
    }

    private Setup confirmedStayLinkBookingFourteenDaysOut() {
        TestCustomer member = newMember();
        givePoints(member, 2000);
        Map<String, Object> request = hotelBooking(member, MIRAMAR_MALAGA, LocalDate.now().plusDays(14), 4);
        request.put("pointsToRedeem", 2000);
        String reference = bookOk(request);
        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-" + reference, null);
        eventually(() -> "CONFIRMED".equals(booking(reference).getString("status")));
        // 4 nights x 110 = 440, 2000 points = 20.00 off, 420.00 paid; 440 points earned on confirmation
        eventually(() -> pointsBalance(member) == 440);
        return new Setup(member, reference);
    }

    @Test
    void cancelled_through_the_website() {
        Setup setup = confirmedStayLinkBookingFourteenDaysOut();

        cancel(setup.reference()).then().statusCode(200)
                .body("refundPercentage", equalTo(100))
                .body("pointsReversed", equalTo(440))
                .body("pointsReturned", equalTo(2000));

        assertThat(booking(setup.reference()).getString("status")).isEqualTo("CANCELLED");
        List<Map<String, Object>> refunds = refundsFor(setup.reference());
        assertThat(refunds).hasSize(1);
        assertThat(money(refunds.get(0).get("amount"))).isEqualByComparingTo("420.00");
        assertThat(pointsBalance(setup.member())).isEqualTo(2000);
        assertThat(historyFor(setup.reference())).extracting(h -> h.get("newStatus"))
                .containsExactly("PENDING", "CANCELLED");
    }

    @Test
    void cancelled_by_a_staylink_message() {
        Setup setup = confirmedStayLinkBookingFourteenDaysOut();

        sendStayLinkMessage("BOOKING_CANCELLED", setup.reference(), "SLK-" + setup.reference(), "CUSTOMER_REQUEST");

        eventually(() -> "CANCELLED".equals(booking(setup.reference()).getString("status")));
        List<Map<String, Object>> refunds = refundsFor(setup.reference());
        assertThat(refunds).hasSize(1);
        assertThat(money(refunds.get(0).get("amount"))).isEqualByComparingTo("210.00");
        assertThat(pointsBalance(setup.member())).isEqualTo(440);
        assertThat(historyFor(setup.reference())).extracting(h -> h.get("newStatus"))
                .containsExactly("PENDING");
    }
}
