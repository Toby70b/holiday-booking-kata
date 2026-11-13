package com.harbourhill.holidays;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;

class CancellationTest extends JourneyTestBase {

    @ParameterizedTest(name = "{0} days before check-in refunds {1}%")
    @CsvSource({
            "30, 100, 360.00",
            "14, 100, 360.00",
            "13, 50, 180.00",
            "3, 50, 180.00",
            "2, 0, 0.00",
            "1, 0, 0.00"
    })
    void customer_cancellation_refund_depends_on_days_before_check_in(int daysBefore, int percent, String refund) {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(daysBefore), 3));

        var response = cancel(reference).then().statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("refundPercentage", equalTo(percent))
                .extract().jsonPath();
        assertThat(money(response.get("refundAmount"))).isEqualByComparingTo(refund);

        List<Map<String, Object>> refunds = refundsFor(reference);
        if (percent == 0) {
            assertThat(refunds).isEmpty();
        } else {
            assertThat(refunds).hasSize(1);
            assertThat(money(refunds.get(0).get("amount"))).isEqualByComparingTo(refund);
            assertThat(refunds.get(0).get("status")).isEqualTo("PENDING");
        }
    }

    @Test
    void cancelling_a_roomvista_booking_cancels_the_reservation_with_roomvista() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2));
        String supplierReference = booking(reference).getString("supplierReference");

        cancel(reference).then().statusCode(200);

        assertThat(supplierRequestCount("DELETE", "/roomvista/v2/reservations/" + supplierReference)).isEqualTo(1);
        assertThat(booking(reference).getString("status")).isEqualTo("CANCELLED");
        assertThat(historyFor(reference)).extracting(h -> h.get("newStatus"))
                .containsExactly("PENDING", "CONFIRMED", "CANCELLED");
    }

    @Test
    void cancelling_a_staylink_booking_sends_a_cancellation_request() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 2));
        String requestId = booking(reference).getString("supplierRequestId");

        cancel(reference).then().statusCode(200).body("refundPercentage", equalTo(100));

        assertThat(supplierRequestCount("POST", "/staylink/api/v1/bookings/" + requestId + "/cancellation-requests"))
                .isEqualTo(1);
    }

    @Test
    void non_refundable_rate_never_refunds_but_can_be_cancelled() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, CASA_AZUL_LISBON, LocalDate.now().plusDays(60), 2));

        cancel(reference).then().statusCode(200)
                .body("status", equalTo("CANCELLED"))
                .body("refundPercentage", equalTo(0));
        assertThat(refundsFor(reference)).isEmpty();
    }

    @Test
    void a_cancelled_booking_cannot_be_cancelled_again() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2));
        cancel(reference).then().statusCode(200);
        cancel(reference).then().statusCode(409);
        assertThat(refundsFor(reference)).hasSize(1);
    }

    @Test
    void a_failed_booking_cannot_be_cancelled() {
        TestCustomer customer = newCustomer();
        String reference = book(hotelBooking(customer, GRAND_PALACE_EDINBURGH, LocalDate.now().plusDays(30), 2))
                .then().statusCode(409).extract().jsonPath().getString("bookingReference");
        cancel(reference).then().statusCode(409);
    }

    @Test
    void cancelling_a_hotel_leaves_a_car_added_to_it_in_place() {
        TestCustomer customer = newCustomer();
        LocalDate arrival = LocalDate.now().plusDays(30);
        String hotel = bookOk(hotelBooking(customer, MIRAMAR_MALAGA, arrival, 5));
        String car = bookOk(Map.of(
                "customerId", customer.id(),
                "bookingType", "CAR",
                "checkInDate", arrival.toString(),
                "checkOutDate", arrival.plusDays(5).toString(),
                "pickupDepot", "AGP",
                "dropoffDepot", "AGP",
                "vehicleGroup", "ECONOMY",
                "driverAge", 40,
                "parentBookingReference", hotel));

        cancel(hotel).then().statusCode(200);

        assertThat(booking(car).getString("status")).isEqualTo("BOOKED");
        List<Map<String, Object>> summaries = given().get("/api/customers/{id}/bookings", customer.id())
                .then().statusCode(200).extract().jsonPath().getList("$");
        Map<String, Object> carSummary = summaries.stream()
                .filter(s -> car.equals(s.get("bookingReference"))).findFirst().orElseThrow();
        assertThat(carSummary.get("linkedTo")).isEqualTo(hotel);
    }

    @Test
    void finance_can_mark_a_refund_paid_once() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1));
        cancel(reference).then().statusCode(200);
        long refundId = ((Number) refundsFor(reference).get(0).get("id")).longValue();

        List<Map<String, Object>> pending = given().get("/api/finance/refunds").then().statusCode(200)
                .extract().jsonPath().getList("$");
        assertThat(pending).extracting(r -> r.get("bookingReference")).contains(reference);

        json().body(Map.of("paidBy", "martin")).post("/api/finance/refunds/{id}/paid", refundId)
                .then().statusCode(200).body("status", equalTo("PAID"));
        json().body(Map.of("paidBy", "martin")).post("/api/finance/refunds/{id}/paid", refundId)
                .then().statusCode(409);
    }
}
