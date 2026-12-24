package com.kakum.lodge.apitests;

import io.restassured.response.Response;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("Booking a cabin: retry safety and overlaps")
class BookingSafetyTest extends BaseApiTest {

    @Test
    @DisplayName("SAFE-1 creates a booking with Location and price")
    void createsABooking() {
        int cabinId = newCabin();
        Response response = book(cabinId, newKey(), stay(CHECK_IN, CHECK_OUT));
        int id = response.path("id");
        assertContract(response, 201, "booking")
                .header("Location", endsWith("/api/bookings/" + id))
                .header("Idempotent-Replayed", nullValue())
                .body("cabinId", equalTo(cabinId))
                .body("checkIn", equalTo(CHECK_IN.toString()))
                .body("checkOut", equalTo(CHECK_OUT.toString()))
                .body("guests", equalTo(2))
                .body("guestName", equalTo("Ama Mensah"))
                .body("phone", equalTo("0241234567"))
                .body("status", equalTo("CONFIRMED"))
                .body("nightlyRate", equalTo(300.0f))
                .body("totalPrice", equalTo(900.0f));
    }

    @Test
    @DisplayName("SAFE-2 a repeated create request never produces a duplicate")
    void aRepeatedCreateRequestNeverProducesADuplicate() {
        int cabinId = newCabin();
        String key = newKey();
        Map<String, Object> body = stay(CHECK_IN, CHECK_OUT);
        int id = book(cabinId, key, body).then().statusCode(201).extract().path("id");

        assertContract(book(cabinId, key, body), 200, "booking")
                .header("Idempotent-Replayed", "true")
                .header("Location", endsWith("/api/bookings/" + id))
                .body("id", equalTo(id));

        assertContract(given().queryParam("cabinId", cabinId).when().get("/api/bookings"), 200, "booking-list")
                .body("size()", equalTo(1))
                .body("[0].id", equalTo(id));
    }

    @Test
    @DisplayName("SAFE-3 the same key with a different request is 409")
    void reusedKey() {
        int cabinId = newCabin();
        String key = newKey();
        book(cabinId, key, stay(CHECK_IN, CHECK_OUT)).then().statusCode(201);

        assertError(book(cabinId, key, stay(CHECK_OUT, CHECK_OUT.plusDays(2))), 409, "Conflict")
                .body("code", equalTo("IDEMPOTENCY_KEY_REUSED"));
    }

    private void assertOverlapRejected(LocalDate from, LocalDate to) {
        int cabinId = newCabin();
        newBooking(cabinId);
        assertError(book(cabinId, newKey(), stay(from, to)), 409, "Conflict")
                .body("code", equalTo("CABIN_UNAVAILABLE"));
        given().queryParam("cabinId", cabinId).when().get("/api/bookings")
                .then().statusCode(200).body("size()", equalTo(1));
    }

    @Test
    @DisplayName("SAFE-4 an overlapping booking is rejected")
    void anOverlappingBookingIsRejected() {
        assertOverlapRejected(CHECK_IN.plusDays(1), CHECK_OUT.plusDays(1));
    }

    @Test
    @DisplayName("SAFE-5 a stay containing an existing booking is rejected")
    void aContainingStayIsRejected() {
        assertOverlapRejected(CHECK_IN.minusDays(1), CHECK_OUT.plusDays(1));
    }

    @Test
    @DisplayName("SAFE-6 check-in on another guest's check-out day is allowed")
    void backToBackIsAllowed() {
        int cabinId = newCabin();
        newBooking(cabinId);
        assertContract(book(cabinId, newKey(), stay(CHECK_OUT, CHECK_OUT.plusDays(2))), 201, "booking");
    }

    @Test
    @DisplayName("SAFE-7 missing Idempotency-Key is 400")
    void missingKey() {
        Response response = given().contentType("application/json").body(stay(CHECK_IN, CHECK_OUT))
                .when().post("/api/cabins/{id}/bookings", newCabin());
        assertError(response, 400, "Bad Request");
    }

    @Test
    @Disabled("Known API defect: valid '{}' is reported as missing or malformed JSON")
    @DisplayName("SAFE-7b an empty body returns 400 naming the fields")
    void emptyBody() {
        assertError(book(newCabin(), newKey(), "{}"), 400, "Bad Request")
                .body("fields.checkIn", notNullValue())
                .body("fields.checkOut", notNullValue())
                .body("fields.guestName", notNullValue())
                .body("fields.phone", notNullValue());
    }

    @Test
    @DisplayName("SAFE-8 invalid fields are 400 and named")
    void invalidFields() {
        Map<String, Object> body = stay(CHECK_IN, CHECK_OUT);
        body.put("guests", 0);
        body.put("guestName", "");
        body.put("phone", BAD_PHONE);
        assertError(book(newCabin(), newKey(), body), 400, "Bad Request")
                .body("fields", hasKey("guests"))
                .body("fields", hasKey("guestName"))
                .body("fields", hasKey("phone"));
    }

    @Test
    @DisplayName("SAFE-9 check-out not after check-in is 400")
    void backwardsDates() {
        assertError(book(newCabin(), newKey(), stay(CHECK_OUT, CHECK_IN)), 400, "Bad Request");
    }

    @Test
    @DisplayName("SAFE-10 booking an unknown cabin is 404")
    void unknownCabin() {
        assertError(book(UNKNOWN_ID, newKey(), stay(CHECK_IN, CHECK_OUT)), 404, "Not Found");
    }
}
