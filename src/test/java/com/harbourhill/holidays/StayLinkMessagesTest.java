package com.harbourhill.holidays;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

class StayLinkMessagesTest extends JourneyTestBase {

    private String pendingStayLinkBooking(TestCustomer customer, LocalDate checkIn, int nights) {
        return bookOk(hotelBooking(customer, MIRAMAR_MALAGA, checkIn, nights));
    }

    private void confirm(String reference) {
        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-" + reference, null);
        eventually(() -> "CONFIRMED".equals(booking(reference).getString("status")));
    }

    @Test
    void confirmation_message_confirms_the_booking_and_awards_points() {
        TestCustomer member = newMember();
        String reference = pendingStayLinkBooking(member, LocalDate.now().plusDays(30), 3);

        confirm(reference);

        assertThat(booking(reference).getString("supplierReference")).isEqualTo("SLK-" + reference);
        assertThat(booking(reference).getInt("pointsEarned")).isEqualTo(330);
        eventually(() -> pointsBalance(member) == 330);
    }

    @Test
    void confirmation_message_awards_points_on_the_price_before_discount() {
        String code = uniqueCode("SUN");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 30));
        TestCustomer member = newMember();
        Map<String, Object> request = hotelBooking(member, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 3);
        request.put("discountCode", code);
        String reference = bookOk(request);
        assertThat(money(booking(reference).get("amountPaid"))).isEqualByComparingTo("300.00");

        confirm(reference);

        eventually(() -> pointsBalance(member) == 330);
    }

    @Test
    void duplicate_confirmation_awards_points_twice() {
        TestCustomer member = newMember();
        String reference = pendingStayLinkBooking(member, LocalDate.now().plusDays(30), 2);

        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-1", null);
        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-1", null);

        eventually(() -> pointsBalance(member) == 440);
        List<Map<String, Object>> statement = given().get("/api/loyalty/members/{email}/statement", member.email())
                .then().statusCode(200).extract().jsonPath().getList("$");
        assertThat(statement).filteredOn(t -> "EARN".equals(t.get("transactionType"))).hasSize(2);
        assertThat(booking(reference).getInt("pointsEarned")).isEqualTo(220);
    }

    @Test
    void rejection_refunds_in_full_but_keeps_the_discount_code_used() {
        String code = uniqueCode("REJ");
        createDiscountCode(Map.of("code", code, "discountType", "PERCENTAGE", "amount", 10));
        TestCustomer customer = newCustomer();
        Map<String, Object> request = hotelBooking(customer, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 2);
        request.put("discountCode", code);
        String reference = bookOk(request);

        sendStayLinkMessage("BOOKING_REJECTED", reference, null, "NO_AVAILABILITY");

        eventually(() -> "REJECTED".equals(booking(reference).getString("status")));
        List<Map<String, Object>> refunds = refundsFor(reference);
        assertThat(refunds).hasSize(1);
        assertThat(money(refunds.get(0).get("amount"))).isEqualByComparingTo("198.00");

        Map<String, Object> retry = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        retry.put("discountCode", code);
        book(retry).then().statusCode(400).body("error", equalTo("INVALID_DISCOUNT_CODE"));
    }

    @Test
    void rejection_does_not_give_back_redeemed_points() {
        TestCustomer member = newMember();
        givePoints(member, 5000);
        Map<String, Object> request = hotelBooking(member, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 2);
        request.put("pointsToRedeem", 5000);
        String reference = bookOk(request);
        assertThat(pointsBalance(member)).isZero();

        sendStayLinkMessage("BOOKING_REJECTED", reference, null, "NO_AVAILABILITY");

        eventually(() -> "REJECTED".equals(booking(reference).getString("status")));
        assertThat(pointsBalance(member)).isZero();
        assertThat(money(refundsFor(reference).get(0).get("amount"))).isEqualByComparingTo("170.00");
    }

    @Test
    void supplier_cancellation_refunds_using_the_customer_cancellation_scale() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(10), 3);
        confirm(reference);

        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "HOTEL_OVERBOOKED");

        eventually(() -> "CANCELLED".equals(booking(reference).getString("status")));
        assertThat(booking(reference).getString("cancellationReason")).contains("HOTEL_OVERBOOKED");
        List<Map<String, Object>> refunds = refundsFor(reference);
        assertThat(refunds).hasSize(1);
        assertThat(money(refunds.get(0).get("amount"))).isEqualByComparingTo("165.00");
    }

    @Test
    void supplier_cancellation_of_a_non_refundable_rate_still_refunds_by_date() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, CASA_AZUL_LISBON, LocalDate.now().plusDays(40), 2));
        confirm(reference);

        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "PROPERTY_CLOSED");

        eventually(() -> refundsFor(reference).size() == 1);
        assertThat(money(refundsFor(reference).get(0).get("amount"))).isEqualByComparingTo("160.00");
    }

    @Test
    void staylink_acknowledging_our_cancellation_raises_a_second_refund() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(30), 2);
        confirm(reference);
        cancel(reference).then().statusCode(200).body("refundPercentage", equalTo(100));
        assertThat(refundsFor(reference)).hasSize(1);

        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "CUSTOMER_REQUEST");

        eventually(() -> refundsFor(reference).size() == 2);
        assertThat(refundsFor(reference)).extracting(r -> money(r.get("amount")).toPlainString())
                .containsExactly("220.00", "220.00");
    }

    @Test
    void duplicate_supplier_cancellation_raises_duplicate_refunds() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(30), 1);
        confirm(reference);

        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "HOTEL_OVERBOOKED");
        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "HOTEL_OVERBOOKED");

        eventually(() -> refundsFor(reference).size() == 2);
    }

    @Test
    void late_confirmation_after_supplier_cancellation_reinstates_the_booking() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(30), 2);

        sendStayLinkMessage("BOOKING_CANCELLED", reference, "SLK-" + reference, "PROPERTY_CLOSED");
        eventually(() -> "CANCELLED".equals(booking(reference).getString("status")));
        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-" + reference, null);

        eventually(() -> "CONFIRMED".equals(booking(reference).getString("status")));
        assertThat(refundsFor(reference)).hasSize(1);
    }

    @Test
    void messages_for_unknown_bookings_and_unreadable_messages_are_dropped() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(30), 2);

        sendStayLinkMessage("BOOKING_CONFIRMED", "HHUNKNWN", "SLK-404", null);
        sendRawStayLinkMessage("this is not json");
        sendStayLinkMessage("INVOICE_ISSUED", reference, "SLK-" + reference, null);
        sendStayLinkMessage("BOOKING_CONFIRMED", reference, "SLK-" + reference, null);

        eventually(() -> "CONFIRMED".equals(booking(reference).getString("status")));
        given().get("/api/bookings/{ref}", "HHUNKNWN").then().statusCode(404);
    }

    @Test
    void queue_changes_are_not_recorded_in_booking_history() {
        TestCustomer customer = newCustomer();
        String reference = pendingStayLinkBooking(customer, LocalDate.now().plusDays(30), 2);
        confirm(reference);

        assertThat(historyFor(reference)).extracting(h -> h.get("newStatus")).containsExactly("PENDING");
    }

    @Test
    void ops_can_confirm_a_booking_whose_message_never_arrived() {
        TestCustomer member = newMember();
        String reference = pendingStayLinkBooking(member, LocalDate.now().plusDays(30), 2);

        json().body(Map.of("supplierReference", "SLK-MANUAL-1", "agent", "gareth"))
                .post("/api/ops/bookings/{ref}/confirm", reference)
                .then().statusCode(200)
                .body("status", equalTo("CONFIRMED"))
                .body("pointsEarned", equalTo(0));

        assertThat(pointsBalance(member)).isZero();
        assertThat(historyFor(reference)).extracting(h -> h.get("changedBy")).containsExactly("web", "gareth");
    }

    @Test
    void ops_failing_a_booking_refunds_and_gives_back_code_and_points() {
        String code = uniqueCode("OPS");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 20));
        TestCustomer member = newMember();
        givePoints(member, 1000);
        Map<String, Object> request = hotelBooking(member, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 2);
        request.put("discountCode", code);
        request.put("pointsToRedeem", 1000);
        String reference = bookOk(request);

        json().body(Map.of("reason", "StayLink never confirmed", "agent", "gareth"))
                .post("/api/ops/bookings/{ref}/fail", reference)
                .then().statusCode(200)
                .body("status", equalTo("FAILED"))
                .body("cancellationReason", containsString("never confirmed"));

        assertThat(money(refundsFor(reference).get(0).get("amount"))).isEqualByComparingTo("190.00");
        assertThat(pointsBalance(member)).isEqualTo(1000);
        Map<String, Object> again = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1);
        again.put("discountCode", code);
        assertThat(money(book(again).then().statusCode(200).extract().jsonPath().get("discountAmount")))
                .isEqualByComparingTo("20.00");
    }
}
