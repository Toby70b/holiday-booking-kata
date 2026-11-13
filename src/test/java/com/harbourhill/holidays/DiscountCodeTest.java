package com.harbourhill.holidays;

import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;

class DiscountCodeTest extends JourneyTestBase {

    private JsonPath bookWithCode(TestCustomer customer, String code, int nights) {
        Map<String, Object> request = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), nights);
        request.put("discountCode", code);
        return book(request).then().statusCode(200).extract().jsonPath();
    }

    @Test
    void percentage_code_reduces_the_price() {
        String code = uniqueCode("SPRING");
        createDiscountCode(Map.of("code", code, "discountType", "PERCENTAGE", "amount", 15));

        JsonPath booking = bookWithCode(newCustomer(), code.toLowerCase(), 3);

        assertThat(booking.getString("discountCode")).isEqualTo(code);
        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("360.00");
        assertThat(money(booking.get("discountAmount"))).isEqualByComparingTo("54.00");
        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("306.00");
    }

    @Test
    void fractional_percentage_is_applied_as_whole_percent() {
        String code = uniqueCode("HALF");
        createDiscountCode(Map.of("code", code, "discountType", "PERCENTAGE", "amount", 12.5));

        JsonPath booking = bookWithCode(newCustomer(), code, 2);

        assertThat(money(booking.get("discountAmount"))).isEqualByComparingTo("28.80");
    }

    @Test
    void fixed_amount_code_cannot_go_below_zero() {
        String code = uniqueCode("BIG");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 500));

        JsonPath booking = bookWithCode(newCustomer(), code, 1);

        assertThat(money(booking.get("discountAmount"))).isEqualByComparingTo("120.00");
        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("0.00");
    }

    @Test
    void minimum_spend_is_checked_against_the_full_price() {
        String code = uniqueCode("MIN");
        createDiscountCode(Map.of("code", code, "discountType", "FIXED_AMOUNT", "amount", 25, "minimumSpend", 300));
        TestCustomer customer = newCustomer();

        Map<String, Object> tooSmall = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2);
        tooSmall.put("discountCode", code);
        book(tooSmall).then().statusCode(400)
                .body("error", equalTo("INVALID_DISCOUNT_CODE"))
                .body("message", containsString("minimum spend"));

        assertThat(money(bookWithCode(customer, code, 3).get("discountAmount"))).isEqualByComparingTo("25.00");
    }

    @Test
    void a_customer_can_use_a_code_once() {
        String code = uniqueCode("ONCE");
        createDiscountCode(Map.of("code", code));
        TestCustomer customer = newCustomer();
        bookWithCode(customer, code, 1);

        Map<String, Object> second = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(40), 1);
        second.put("discountCode", code);
        book(second).then().statusCode(400).body("message", containsString("already been used"));

        bookWithCode(newCustomer(), code, 1);
    }

    @Test
    void cancelling_a_booking_does_not_give_the_code_back() {
        String code = uniqueCode("GONE");
        createDiscountCode(Map.of("code", code));
        TestCustomer customer = newCustomer();
        String reference = bookWithCode(customer, code, 1).getString("bookingReference");
        cancel(reference).then().statusCode(200);

        Map<String, Object> again = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(40), 1);
        again.put("discountCode", code);
        book(again).then().statusCode(400);
    }

    @Test
    void usage_limit_applies_across_customers() {
        String code = uniqueCode("LTD");
        createDiscountCode(Map.of("code", code, "maxRedemptions", 2));
        bookWithCode(newCustomer(), code, 1);
        bookWithCode(newCustomer(), code, 1);

        Map<String, Object> third = hotelBooking(newCustomer(), QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1);
        third.put("discountCode", code);
        book(third).then().statusCode(400).body("error", equalTo("INVALID_DISCOUNT_CODE"));

        given().get("/api/admin/discount-codes/{code}", code).then().statusCode(200)
                .body("timesRedeemed", equalTo(2));
    }

    @Test
    void code_outside_its_dates_or_deactivated_is_rejected() {
        String expired = uniqueCode("OLD");
        createDiscountCode(Map.of("code", expired,
                "validFrom", LocalDate.now().minusDays(60).toString(),
                "validTo", LocalDate.now().minusDays(1).toString()));
        String future = uniqueCode("NEW");
        createDiscountCode(Map.of("code", future,
                "validFrom", LocalDate.now().plusDays(1).toString(),
                "validTo", LocalDate.now().plusDays(60).toString()));
        String withdrawn = uniqueCode("OFF");
        createDiscountCode(Map.of("code", withdrawn));
        json().post("/api/admin/discount-codes/{code}/deactivate", withdrawn).then().statusCode(200);

        TestCustomer customer = newCustomer();
        for (String code : new String[]{expired, future, withdrawn, "NOSUCHCODE"}) {
            Map<String, Object> request = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1);
            request.put("discountCode", code);
            book(request).then().statusCode(400).body("error", equalTo("INVALID_DISCOUNT_CODE"));
        }
    }

    @Test
    void sold_out_booking_does_not_use_the_code() {
        String code = uniqueCode("SOLD");
        createDiscountCode(Map.of("code", code));
        TestCustomer customer = newCustomer();
        Map<String, Object> soldOut = hotelBooking(customer, GRAND_PALACE_EDINBURGH, LocalDate.now().plusDays(30), 1);
        soldOut.put("discountCode", code);
        book(soldOut).then().statusCode(409);

        bookWithCode(customer, code, 1);
    }

    @Test
    void duplicate_or_invalid_codes_cannot_be_created() {
        String code = uniqueCode("DUP");
        createDiscountCode(Map.of("code", code));
        json().body(Map.of("code", code, "discountType", "PERCENTAGE", "amount", 5,
                        "validFrom", LocalDate.now().toString(), "validTo", LocalDate.now().plusDays(1).toString()))
                .post("/api/admin/discount-codes").then().statusCode(409);
        json().body(Map.of("code", uniqueCode("PCT"), "discountType", "PERCENTAGE", "amount", 150,
                        "validFrom", LocalDate.now().toString(), "validTo", LocalDate.now().plusDays(1).toString()))
                .post("/api/admin/discount-codes").then().statusCode(400);
    }
}
