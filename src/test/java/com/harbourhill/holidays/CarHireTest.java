package com.harbourhill.holidays;

import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.nullValue;

class CarHireTest extends JourneyTestBase {

    private Map<String, Object> carRequest(TestCustomer customer, LocalDate pickup, int days, String group, int age) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerId", customer.id());
        body.put("bookingType", "CAR");
        body.put("checkInDate", pickup.toString());
        body.put("checkOutDate", pickup.plusDays(days).toString());
        body.put("pickupDepot", "agp");
        body.put("dropoffDepot", "agp");
        body.put("vehicleGroup", group);
        body.put("driverAge", age);
        return body;
    }

    private Map<String, Object> legacyCarRequest(TestCustomer customer, LocalDate pickup, int days, String group, Integer age) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerId", customer.id());
        body.put("pickupDepot", "bhx");
        body.put("dropoffDepot", "bhx");
        body.put("pickupDate", pickup.toString());
        body.put("dropoffDate", pickup.plusDays(days).toString());
        body.put("vehicleGroup", group);
        if (age != null) {
            body.put("driverAge", age);
        }
        return body;
    }

    @Test
    void car_hire_is_booked_with_driveaway_and_priced_per_day() {
        TestCustomer customer = newCustomer();
        LocalDate pickup = LocalDate.now().plusDays(20);

        JsonPath booking = book(carRequest(customer, pickup, 4, "compact", 40))
                .then().statusCode(200)
                .body("bookingType", equalTo("CAR"))
                .body("status", equalTo("BOOKED"))
                .body("supplierCode", equalTo("DRIVEAWAY"))
                .body("pickupDepot", equalTo("AGP"))
                .body("vehicleGroup", equalTo("COMPACT"))
                .body("hotel", nullValue())
                .extract().jsonPath();

        assertThat(booking.getString("bookingReference")).matches("HHC[A-Z0-9]{6}");
        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("166.00");
        assertThat(supplierRequestCountWithBody("POST", "/driveaway/api/rentals", "\"carGroup\":\"CDMR\"")).isGreaterThanOrEqualTo(1);
        assertThat(supplierRequestCountWithBody("POST", "/driveaway/api/rentals",
                booking.getString("bookingReference"))).isEqualTo(1);
    }

    @Test
    void young_drivers_pay_a_daily_surcharge() {
        JsonPath booking = book(carRequest(newCustomer(), LocalDate.now().plusDays(20), 3, "ECONOMY", 23))
                .then().statusCode(200).extract().jsonPath();
        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("141.00");
    }

    @Test
    void same_day_return_is_charged_as_one_day() {
        JsonPath booking = book(carRequest(newCustomer(), LocalDate.now().plusDays(20), 0, "SUV", 30))
                .then().statusCode(200).extract().jsonPath();
        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("78.00");
    }

    @Test
    void drivers_under_21_are_refused() {
        book(carRequest(newCustomer(), LocalDate.now().plusDays(20), 3, "ECONOMY", 20))
                .then().statusCode(400).body("error", equalTo("VALIDATION_FAILED"));
    }

    @Test
    void unknown_vehicle_group_is_refused() {
        book(carRequest(newCustomer(), LocalDate.now().plusDays(20), 3, "LIMO", 30)).then().statusCode(400);
    }

    @Test
    void car_hire_earns_points_for_members() {
        TestCustomer member = newMember();
        book(carRequest(member, LocalDate.now().plusDays(20), 2, "ESTATE", 30))
                .then().statusCode(200).body("pointsEarned", equalTo(110));
        assertThat(pointsBalance(member)).isEqualTo(110);
    }

    @Test
    void discount_codes_apply_to_car_hire_and_are_checked_against_the_pickup_date() {
        String code = uniqueCode("CAR");
        createDiscountCode(Map.of("code", code, "discountType", "PERCENTAGE", "amount", 10,
                "validFrom", LocalDate.now().plusDays(50).toString(),
                "validTo", LocalDate.now().plusDays(70).toString()));
        Map<String, Object> request = carRequest(newCustomer(), LocalDate.now().plusDays(60), 2, "ESTATE", 30);
        request.put("discountCode", code);

        JsonPath booking = book(request).then().statusCode(200).extract().jsonPath();

        assertThat(money(booking.get("discountAmount"))).isEqualByComparingTo("11.00");
        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("99.00");
    }

    @Test
    void points_can_pay_for_all_of_a_car() {
        TestCustomer member = newMember();
        givePoints(member, 20_000);
        Map<String, Object> request = carRequest(member, LocalDate.now().plusDays(20), 1, "ECONOMY", 30);
        request.put("pointsToRedeem", 20_000);

        JsonPath booking = book(request).then().statusCode(200).extract().jsonPath();

        assertThat(money(booking.get("amountPaid"))).isEqualByComparingTo("0.00");
        assertThat(pointsBalance(member)).isZero();
    }

    @Test
    void car_details_are_available_from_the_car_hire_endpoint() {
        String reference = bookOk(carRequest(newCustomer(), LocalDate.now().plusDays(20), 2, "SUV", 24));

        given().get("/api/car-hire/bookings/{ref}", reference).then().statusCode(200)
                .body("bookingReference", equalTo(reference))
                .body("pickupLocationCode", equalTo("AGP"))
                .body("returnLocationCode", equalTo("AGP"))
                .body("vehicleGroup", equalTo("SUV"))
                .body("youngDriver", equalTo(true))
                .body("dailyRatePence", equalTo(7800))
                .body("status", equalTo("BOOKED"));
    }

    @Test
    void original_car_hire_endpoint_still_books_cars() {
        TestCustomer member = newMember();
        LocalDate pickup = LocalDate.now().plusDays(15);

        JsonPath booking = json().body(legacyCarRequest(member, pickup, 3, "ECONOMY", null))
                .post("/api/car-hire/bookings")
                .then().statusCode(200)
                .body("status", equalTo("BOOKED"))
                .body("pickupDepot", equalTo("bhx"))
                .body("driverAge", equalTo(30))
                .body("pointsEarned", equalTo(0))
                .extract().jsonPath();

        assertThat(money(booking.get("totalPrice"))).isEqualByComparingTo("96.00");
        assertThat(pointsBalance(member)).isZero();

        given().get("/api/car-hire/bookings/{ref}", booking.getString("bookingReference")).then().statusCode(200)
                .body("pickupLocationCode", equalTo("bhx"))
                .body("dailyRatePence", nullValue());
    }

    @Test
    void original_car_hire_endpoint_accepts_drivers_under_21() {
        json().body(legacyCarRequest(newCustomer(), LocalDate.now().plusDays(15), 2, "COMPACT", 19))
                .post("/api/car-hire/bookings")
                .then().statusCode(200)
                .body("driverAge", equalTo(19));
    }

    @Test
    void car_can_be_added_to_a_hotel_booking_through_either_endpoint() {
        TestCustomer customer = newCustomer();
        LocalDate arrival = LocalDate.now().plusDays(30);
        String hotel = bookOk(hotelBooking(customer, QUAYSIDE_BRISTOL, arrival, 3));
        long hotelId = booking(hotel).getLong("id");

        Map<String, Object> viaBookings = carRequest(customer, arrival, 3, "ECONOMY", 35);
        viaBookings.put("parentBookingReference", hotel);
        book(viaBookings).then().statusCode(200).body("parentBookingId", equalTo((int) hotelId));

        Map<String, Object> viaCarHire = legacyCarRequest(customer, arrival, 3, "ECONOMY", 35);
        viaCarHire.put("hotelBookingReference", hotel);
        json().body(viaCarHire).post("/api/car-hire/bookings").then().statusCode(200)
                .body("parentBookingId", equalTo((int) hotelId));

        Map<String, Object> badParent = carRequest(customer, arrival, 3, "ECONOMY", 35);
        badParent.put("parentBookingReference", "HHNOPE00");
        book(badParent).then().statusCode(404);

        Map<String, Object> badParentLegacy = legacyCarRequest(customer, arrival, 3, "ECONOMY", 35);
        badParentLegacy.put("hotelBookingReference", "HHNOPE00");
        json().body(badParentLegacy).post("/api/car-hire/bookings").then().statusCode(200)
                .body("parentBookingId", nullValue());
    }

    @Test
    void car_cancelled_two_or_more_days_before_pickup_is_refunded_in_full() {
        String reference = bookOk(carRequest(newCustomer(), LocalDate.now().plusDays(2), 2, "ECONOMY", 30));
        String rentalId = booking(reference).getString("supplierReference");

        cancel(reference).then().statusCode(200).body("refundPercentage", equalTo(100));

        assertThat(supplierRequestCount("DELETE", "/driveaway/api/rentals/" + rentalId)).isEqualTo(1);
        assertThat(money(refundsFor(reference).get(0).get("amount"))).isEqualByComparingTo("64.00");
    }

    @Test
    void car_cancelled_the_day_before_pickup_differs_by_endpoint() {
        String viaBookings = bookOk(carRequest(newCustomer(), LocalDate.now().plusDays(1), 2, "ECONOMY", 30));
        cancel(viaBookings).then().statusCode(200).body("refundPercentage", equalTo(0));
        assertThat(refundsFor(viaBookings)).isEmpty();

        String viaCarHire = bookOk(carRequest(newCustomer(), LocalDate.now().plusDays(1), 2, "ECONOMY", 30));
        given().delete("/api/car-hire/bookings/{ref}", viaCarHire).then().statusCode(200)
                .body("status", equalTo("CANCELLED"));
        assertThat(money(refundsFor(viaCarHire).get(0).get("amount"))).isEqualByComparingTo("64.00");
    }

    @Test
    void cancelling_a_car_through_the_car_hire_endpoint_keeps_points_earned() {
        TestCustomer member = newMember();
        String reference = bookOk(carRequest(member, LocalDate.now().plusDays(10), 2, "ECONOMY", 30));
        assertThat(pointsBalance(member)).isEqualTo(64);

        given().delete("/api/car-hire/bookings/{ref}", reference).then().statusCode(200);
        given().delete("/api/car-hire/bookings/{ref}", reference).then().statusCode(409);

        assertThat(pointsBalance(member)).isEqualTo(64);
    }

    @Test
    void hotel_bookings_are_not_visible_on_the_car_hire_endpoint() {
        String hotel = bookOk(hotelBooking(newCustomer(), QUAYSIDE_BRISTOL, LocalDate.now().plusDays(30), 1));
        given().get("/api/car-hire/bookings/{ref}", hotel).then().statusCode(404);
    }
}
