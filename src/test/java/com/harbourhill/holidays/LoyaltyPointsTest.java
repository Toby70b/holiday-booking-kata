package com.harbourhill.holidays;

import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

class LoyaltyPointsTest extends JourneyTestBase {

    @Test
    void members_earn_a_point_per_whole_pound_paid_on_confirmation() {
        String code = uniqueCode("PTS");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 10.5));
        TestCustomer member = newMember();
        Map<String, Object> request = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        request.put("discountCode", code);

        book(request).then().statusCode(200).body("pointsEarned", equalTo(229));

        assertThat(pointsBalance(member)).isEqualTo(229);
    }

    @Test
    void customers_who_are_not_members_earn_nothing() {
        TestCustomer customer = newCustomer();
        book(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2))
                .then().statusCode(200).body("pointsEarned", equalTo(0));
        given().get("/api/loyalty/members/{email}", customer.email()).then().statusCode(404);
    }

    @Test
    void points_can_pay_for_part_of_a_booking() {
        TestCustomer member = newMember();
        givePoints(member, 10_000);
        Map<String, Object> request = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        request.put("pointsToRedeem", 10_000);

        JsonPath booking = book(request).then().statusCode(200).extract().jsonPath();

        assertThat(booking.getInt("pointsRedeemed")).isEqualTo(10_000);
        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("140.00");
        assertThat(booking.getInt("pointsEarned")).isEqualTo(140);
        assertThat(pointsBalance(member)).isEqualTo(140);
    }

    @Test
    void points_cannot_cover_more_than_half_of_the_price_after_discount() {
        String code = uniqueCode("HALF");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 40));
        TestCustomer member = newMember();
        givePoints(member, 20_000);
        Map<String, Object> request = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        request.put("discountCode", code);
        request.put("pointsToRedeem", 10_001);

        book(request).then().statusCode(400).body("error", equalTo("VALIDATION_FAILED"));

        request.put("pointsToRedeem", 10_000);
        book(request).then().statusCode(200);
    }

    @Test
    void cannot_redeem_more_points_than_the_balance() {
        TestCustomer member = newMember();
        givePoints(member, 100);
        Map<String, Object> request = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        request.put("pointsToRedeem", 101);
        book(request).then().statusCode(400).body("error", equalTo("INSUFFICIENT_POINTS"));
    }

    @Test
    void cancelling_returns_redeemed_points_in_full_even_with_a_partial_refund() {
        TestCustomer member = newMember();
        givePoints(member, 6000);
        Map<String, Object> request = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(7), 2);
        request.put("pointsToRedeem", 6000);
        String reference = bookOk(request);
        assertThat(pointsBalance(member)).isEqualTo(180);

        cancel(reference).then().statusCode(200)
                .body("refundPercentage", equalTo(50))
                .body("pointsReversed", equalTo(180))
                .body("pointsReturned", equalTo(6000));

        assertThat(pointsBalance(member)).isEqualTo(6000);
        assertThat(money(refundsFor(reference).get(0).get("amount"))).isEqualByComparingTo("90.00");
    }

    @Test
    void reversing_earned_points_can_take_the_balance_negative() {
        TestCustomer member = newMember();
        String first = bookOk(hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2));
        assertThat(pointsBalance(member)).isEqualTo(240);
        Map<String, Object> spend = hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(60), 1);
        spend.put("pointsToRedeem", 240);
        bookOk(spend);

        cancel(first).then().statusCode(200);

        assertThat(pointsBalance(member)).isEqualTo(-240 + 117);
    }

    @Test
    void statement_lists_every_movement() {
        TestCustomer member = newMember();
        givePoints(member, 500);
        String reference = bookOk(hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1));
        cancel(reference).then().statusCode(200);

        List<Map<String, Object>> statement = given().get("/api/loyalty/members/{email}/statement", member.email())
                .then().statusCode(200).extract().jsonPath().getList("$");
        assertThat(statement).extracting(t -> t.get("transactionType"))
                .containsExactly("ADJUSTMENT", "EARN", "REVERSAL");
        assertThat(statement).extracting(t -> t.get("points")).containsExactly(500, 120, -120);
    }

    @Test
    void goodwill_adjustments_need_a_reason_and_cannot_overdraw() {
        TestCustomer member = newMember();
        json().body(Map.of("points", 100, "agent", "donna"))
                .post("/api/loyalty/members/{email}/adjustments", member.email()).then().statusCode(400);
        json().body(Map.of("points", -1, "reason", "Correction", "agent", "donna"))
                .post("/api/loyalty/members/{email}/adjustments", member.email()).then().statusCode(400);
    }

    @Test
    void members_cannot_enrol_twice() {
        TestCustomer member = newMember();
        json().body(Map.of("email", member.email())).post("/api/loyalty/members").then().statusCode(409);
    }

    @Test
    void changing_a_customers_email_leaves_their_points_behind() {
        TestCustomer member = newMember();
        givePoints(member, 750);
        String newEmail = "moved-" + member.email();
        json().body(Map.of("firstName", "Alex", "lastName", "Morgan", "email", newEmail))
                .put("/api/customers/{id}", member.id())
                .then().statusCode(200).body("email", equalTo(newEmail));

        given().get("/api/loyalty/members/{email}", newEmail).then().statusCode(404);
        assertThat(pointsBalance(member)).isEqualTo(750);
        book(hotelBooking(member, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1))
                .then().statusCode(200).body("pointsEarned", equalTo(0));
    }

    @Test
    void redemption_quote_is_capped_by_balance_and_price() {
        TestCustomer member = newMember();
        givePoints(member, 3000);
        given().queryParam("price", 100)
                .get("/api/loyalty/members/{email}/redemption-quote", member.email())
                .then().statusCode(200)
                .body("balance", equalTo(3000))
                .body("maxRedeemablePoints", equalTo(3000));
        given().queryParam("price", 40)
                .get("/api/loyalty/members/{email}/redemption-quote", member.email())
                .then().statusCode(200)
                .body("maxRedeemablePoints", equalTo(2000));
    }
}
