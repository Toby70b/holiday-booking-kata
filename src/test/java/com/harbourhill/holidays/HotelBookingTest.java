package com.harbourhill.holidays;

import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

class HotelBookingTest extends JourneyTestBase {

    @Test
    void hotel_catalogue_lists_active_hotels() {
        List<Map<String, Object>> hotels = given().get("/api/hotels").then().statusCode(200)
                .extract().jsonPath().getList("$");
        assertThat(hotels).extracting(h -> h.get("name"))
                .contains("The Quayside Hotel", "Hotel Miramar", "Casa Azul");
    }

    @Test
    void quote_prices_nights_at_the_nightly_rate() {
        LocalDate checkIn = LocalDate.now().plusDays(30);
        given().queryParam("checkIn", checkIn.toString())
                .queryParam("checkOut", checkIn.plusDays(3).toString())
                .get("/api/hotels/{id}/quote", hotelId(QUAYSIDE_BRISTOL))
                .then().statusCode(200)
                .body("nights", equalTo(3))
                .body("ratePlan", equalTo("FLEX"))
                .body("freeCancellationUntil", equalTo(checkIn.minusDays(14).toString()));
    }

    @Test
    void booking_a_roomvista_hotel_is_confirmed_immediately() {
        TestCustomer customer = newCustomer();
        LocalDate checkIn = LocalDate.now().plusDays(40);

        JsonPath booking = book(hotelBooking(customer, QUAYSIDE_BRISTOL, checkIn, 3))
                .then().statusCode(200)
                .body("status", equalTo("CONFIRMED"))
                .body("bookingType", equalTo("HOTEL"))
                .body("supplierCode", equalTo("ROOMVISTA"))
                .body("supplierReference", notNullValue())
                .body("leadGuestName", equalTo("Alex Morgan"))
                .extract().jsonPath();

        assertThat(booking.getString("bookingReference")).matches("HH[A-Z0-9]{6}");
        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("360.00");
        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("360.00");

        String reference = booking.getString("bookingReference");
        assertThat(supplierRequestCountWithBody("POST", "/roomvista/v2/reservations", reference)).isEqualTo(1);
        assertThat(supplierRequestCountWithBody("POST", "/roomvista/v2/reservations",
                "\"arrival\":\"" + checkIn.format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "\"")).isGreaterThanOrEqualTo(1);

        assertThat(historyFor(reference)).extracting(h -> h.get("newStatus"))
                .containsExactly("PENDING", "CONFIRMED");
    }

    @Test
    void lead_guest_name_can_differ_from_the_customer() {
        TestCustomer customer = newCustomer();
        Map<String, Object> request = hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(20), 1);
        request.put("leadGuestName", "Jo Morgan");
        book(request).then().statusCode(200).body("leadGuestName", equalTo("Jo Morgan"));
    }

    @Test
    void sold_out_roomvista_hotel_fails_and_the_failed_booking_is_kept() {
        TestCustomer customer = newCustomer();

        String reference = book(hotelBooking(customer, GRAND_PALACE_EDINBURGH, LocalDate.now().plusDays(25), 2))
                .then().statusCode(409)
                .body("error", equalTo("NO_AVAILABILITY"))
                .extract().jsonPath().getString("bookingReference");

        assertThat(booking(reference).getString("status")).isEqualTo("FAILED");
        assertThat(refundsFor(reference)).isEmpty();
    }

    @Test
    void roomvista_on_request_reservation_is_shown_as_confirmed() {
        TestCustomer customer = newCustomer();

        book(hotelBooking(customer, OLD_MILL_KESWICK, LocalDate.now().plusDays(25), 2))
                .then().statusCode(200)
                .body("status", equalTo("CONFIRMED"))
                .body("supplierReference", containsString("RVOR"));
    }

    @Test
    void booking_a_staylink_hotel_waits_for_the_supplier() {
        TestCustomer customer = newCustomer();

        JsonPath booking = book(hotelBooking(customer, MIRAMAR_MALAGA, LocalDate.now().plusDays(30), 4))
                .then().statusCode(200)
                .body("status", equalTo("PENDING"))
                .body("supplierCode", equalTo("STAYLINK"))
                .body("supplierRequestId", notNullValue())
                .extract().jsonPath();

        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("440.00");
        assertThat(supplierRequestCountWithBody("POST", "/staylink/api/v1/booking-requests",
                booking.getString("bookingReference"))).isEqualTo(1);

        List<Map<String, Object>> pending = given().get("/api/ops/bookings/pending").then().statusCode(200)
                .extract().jsonPath().getList("$");
        assertThat(pending).extracting(b -> b.get("bookingReference")).contains(booking.getString("bookingReference"));
    }

    @Test
    void check_in_must_be_after_today() {
        TestCustomer customer = newCustomer();
        book(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now(), 2))
                .then().statusCode(400)
                .body("error", equalTo("VALIDATION_FAILED"));
    }

    @Test
    void stays_longer_than_28_nights_are_rejected() {
        TestCustomer customer = newCustomer();
        book(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(10), 29))
                .then().statusCode(400)
                .body("message", containsString("28 nights"));
        book(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(10), 28))
                .then().statusCode(200);
    }

    @Test
    void guests_above_the_hotel_maximum_are_rejected() {
        TestCustomer customer = newCustomer();
        Map<String, Object> request = hotelBooking(customer, CASA_AZUL_LISBON, LocalDate.now().plusDays(10), 2);
        request.put("guests", 4);
        book(request).then().statusCode(400).body("error", equalTo("VALIDATION_FAILED"));
    }

    @Test
    void unknown_customer_is_rejected() {
        Map<String, Object> request = hotelBooking(new TestCustomer(999_999L, "nobody@example.com"),
                QUAYSIDE_BRISTOL, LocalDate.now().plusDays(10), 2);
        book(request).then().statusCode(400);
    }

    @Test
    void unknown_booking_reference_is_not_found() {
        given().get("/api/bookings/{ref}", "HHNOPE00").then().statusCode(404);
    }

    @Test
    void customer_booking_list_shows_cancellable_flag_and_free_cancellation_date() {
        TestCustomer customer = newCustomer();
        LocalDate farAway = LocalDate.now().plusDays(30);
        String later = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, farAway, 2));
        String soon = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(2), 2));

        List<Map<String, Object>> all = given().get("/api/customers/{id}/bookings", customer.id())
                .then().statusCode(200).extract().jsonPath().getList("$");
        assertThat(all).hasSize(2);
        Map<String, Object> laterSummary = all.stream().filter(b -> later.equals(b.get("bookingReference"))).findFirst().orElseThrow();
        Map<String, Object> soonSummary = all.stream().filter(b -> soon.equals(b.get("bookingReference"))).findFirst().orElseThrow();
        assertThat(laterSummary.get("cancellable")).isEqualTo(true);
        assertThat(laterSummary.get("freeCancellationUntil")).isEqualTo(farAway.minusDays(14).toString());
        assertThat(soonSummary.get("cancellable")).isEqualTo(false);

        List<Map<String, Object>> cancellable = given().queryParam("cancellable", true)
                .get("/api/customers/{id}/bookings", customer.id())
                .then().statusCode(200).extract().jsonPath().getList("$");
        assertThat(cancellable).extracting(b -> b.get("bookingReference")).containsExactly(later);

        // and the one the list calls "not cancellable" can still be cancelled
        cancel(soon).then().statusCode(200).body("refundPercentage", equalTo(0));
    }

    @Test
    void customer_care_notes_are_kept_against_a_booking() {
        TestCustomer customer = newCustomer();
        String reference = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 2));
        json().body(Map.of("author", "donna", "text", "Customer asked for a quiet room"))
                .post("/api/bookings/{ref}/notes", reference).then().statusCode(200);
        given().get("/api/bookings/{ref}/notes", reference).then().statusCode(200)
                .body("[0].text", equalTo("Customer asked for a quiet room"));
    }

    @Test
    void duplicate_customer_email_is_rejected() {
        TestCustomer customer = newCustomer();
        json().body(Map.of("firstName", "Other", "lastName", "Person", "email", customer.email().toUpperCase()))
                .post("/api/customers").then().statusCode(409);
    }
}
