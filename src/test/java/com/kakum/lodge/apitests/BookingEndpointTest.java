package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("Booking endpoints (/api/bookings)")
class BookingEndpointTest extends BaseApiTest {

    private static Response post(Object body) {
        return given().contentType(ContentType.JSON).body(body).when().post("/api/bookings");
    }

    private static Response put(long id, Object body) {
        return given().contentType(ContentType.JSON).body(body).when().put("/api/bookings/{id}", id);
    }

    private static Response get(long id) {
        return given().when().get("/api/bookings/{id}", id);
    }

    @Test
    @DisplayName("BKG-1 lists bookings, optionally by cabin")
    void listsBookings() {
        int cabinId = newCabin();
        int id = newBooking(cabinId);
        assertContract(given().when().get("/api/bookings"), 200, "booking-list")
                .body("id", hasItem(id));
        assertContract(given().queryParam("cabinId", cabinId).when().get("/api/bookings"), 200, "booking-list")
                .body("cabinId", everyItem(equalTo(cabinId)));
    }

    @Test
    @DisplayName("BKG-2 returns one booking")
    void getsABooking() {
        int cabinId = newCabin();
        int id = newBooking(cabinId);
        assertContract(get(id), 200, "booking")
                .body("id", equalTo(id))
                .body("cabinId", equalTo(cabinId))
                .body("totalPrice", equalTo(900.0f));
    }

    @Test
    @DisplayName("BKG-3 unknown booking is 404")
    void unknownBooking() {
        assertError(get(UNKNOWN_ID), 404, "Not Found");
    }

    @Test
    @DisplayName("BKG-4 POST creates a booking with a Location header")
    void createsABooking() {
        int cabinId = newCabin();
        Response response = post(booking(cabinId, CHECK_IN, CHECK_OUT));
        int id = response.path("id");
        assertContract(response, 201, "booking")
                .header("Location", endsWith("/api/bookings/" + id))
                .body("cabinId", equalTo(cabinId))
                .body("status", equalTo("CONFIRMED"));
    }

    @Test
    @DisplayName("BKG-5 POST with missing and invalid fields is 400")
    void rejectsAnInvalidBooking() {
        assertError(post("{\"guests\":0}"), 400, "Bad Request")
                .body("fields", hasKey("cabinId"))
                .body("fields", hasKey("checkIn"))
                .body("fields", hasKey("checkOut"))
                .body("fields", hasKey("guests"))
                .body("fields", hasKey("guestName"))
                .body("fields", hasKey("phone"));
    }

    @Test
    @DisplayName("BKG-6 POST for an unknown cabin is 404")
    void postForUnknownCabin() {
        assertError(post(booking(UNKNOWN_ID, CHECK_IN, CHECK_OUT)), 404, "Not Found");
    }

    @Test
    @DisplayName("BKG-7 PUT changes a booking and stores it")
    void updatesABooking() {
        int cabinId = newCabin();
        int id = newBooking(cabinId);
        assertContract(put(id, booking(cabinId, CHECK_IN, CHECK_OUT.plusDays(1))), 200, "booking")
                .body("checkOut", equalTo(CHECK_OUT.plusDays(1).toString()));
        assertContract(get(id), 200, "booking")
                .body("checkOut", equalTo(CHECK_OUT.plusDays(1).toString()));
    }

    @Test
    @DisplayName("BKG-8 PUT with backwards dates is 400")
    void putWithBackwardsDates() {
        int cabinId = newCabin();
        int id = newBooking(cabinId);
        assertError(put(id, booking(cabinId, CHECK_OUT, CHECK_IN)), 400, "Bad Request");
    }

    @Test
    @DisplayName("BKG-9 PUT on an unknown booking is 404")
    void putUnknownBooking() {
        assertError(put(UNKNOWN_ID, booking(newCabin(), CHECK_IN, CHECK_OUT)), 404, "Not Found");
    }

    @Test
    @DisplayName("BKG-10 DELETE cancels a booking and frees the dates")
    void cancelsABooking() {
        int cabinId = newCabin();
        int id = newBooking(cabinId);
        given().when().delete("/api/bookings/{id}", id).then().statusCode(204).body(emptyString());
        assertError(get(id), 404, "Not Found");
        book(cabinId, newKey(), stay(CHECK_IN, CHECK_OUT)).then().statusCode(201);
    }

    @Test
    @DisplayName("BKG-11 DELETE on an unknown booking is 404")
    void deleteUnknownBooking() {
        assertError(given().when().delete("/api/bookings/{id}", UNKNOWN_ID), 404, "Not Found");
    }

    @Test
    @Disabled("Known defect KD-1: the older POST /api/bookings does not check for overlaps")
    @DisplayName("KD-1 POST /api/bookings should reject an overlap")
    void oldPostRejectsAnOverlap() {
        int cabinId = newCabin();
        newBooking(cabinId);
        post(booking(cabinId, CHECK_IN, CHECK_OUT)).then().statusCode(409);
    }

    @Test
    @Disabled("Known defect KD-2: PUT /api/bookings/{id} does not check for overlaps")
    @DisplayName("KD-2 PUT should reject moving a booking onto another")
    void putRejectsAnOverlap() {
        int cabinId = newCabin();
        newBooking(cabinId);
        int second = book(cabinId, newKey(), stay(CHECK_OUT, CHECK_OUT.plusDays(2)))
                .then().statusCode(201).extract().path("id");
        put(second, booking(cabinId, CHECK_IN, CHECK_OUT)).then().statusCode(409);
    }
}
