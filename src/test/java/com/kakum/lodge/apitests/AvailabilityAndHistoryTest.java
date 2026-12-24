package com.kakum.lodge.apitests;

import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("Availability and history")
class AvailabilityAndHistoryTest extends BaseApiTest {

    private static Response availability(long cabinId, Object from, Object to) {
        return given().queryParam("from", from.toString()).queryParam("to", to.toString())
                .when().get("/api/cabins/{id}/availability", cabinId);
    }

    private static Response history(long id) {
        return given().when().get("/api/bookings/{id}/history", id);
    }

    @Test
    @DisplayName("AVL-1 free dates are available with a quote")
    void freeDates() {
        int cabinId = newCabin();
        assertContract(availability(cabinId, CHECK_IN, CHECK_OUT), 200, "availability")
                .body("cabinId", equalTo(cabinId))
                .body("from", equalTo(CHECK_IN.toString()))
                .body("to", equalTo(CHECK_OUT.toString()))
                .body("available", equalTo(true))
                .body("bookedRanges", empty())
                .body("quote.nightlyRate", equalTo(300.0f))
                .body("quote.totalPrice", equalTo(900.0f));
    }

    @Test
    @DisplayName("AVL-2 booked dates are unavailable and listed")
    void bookedDates() {
        int cabinId = newCabin();
        newBooking(cabinId);
        assertContract(availability(cabinId, CHECK_IN, CHECK_OUT), 200, "availability")
                .body("available", equalTo(false))
                .body("bookedRanges.size()", equalTo(1))
                .body("bookedRanges[0].checkIn", equalTo(CHECK_IN.toString()))
                .body("bookedRanges[0].checkOut", equalTo(CHECK_OUT.toString()));
    }

    @Test
    @DisplayName("AVL-3 backwards, badly formatted or missing dates are 400")
    void badDates() {
        int cabinId = newCabin();
        assertError(availability(cabinId, CHECK_OUT, CHECK_IN), 400, "Bad Request");
        assertError(availability(cabinId, "soon", CHECK_OUT), 400, "Bad Request");
        assertError(given().when().get("/api/cabins/{id}/availability", cabinId), 400, "Bad Request");
    }

    @Test
    @DisplayName("AVL-4 unknown cabin is 404")
    void unknownCabin() {
        assertError(availability(UNKNOWN_ID, CHECK_IN, CHECK_OUT), 404, "Not Found");
    }

    @Test
    @DisplayName("HIS-1 history survives cancellation")
    void historyAfterCancellation() {
        int id = newBooking(newCabin());
        given().when().delete("/api/bookings/{id}", id).then().statusCode(204);
        assertContract(history(id), 200, "history")
                .body("bookingId", equalTo(id))
                .body("currentStatus", equalTo("CANCELLED"))
                .body("events.type", contains("CREATED", "CANCELLED"));
    }

    @Test
    @DisplayName("HIS-2 history of an unknown booking is 404")
    void unknownHistory() {
        assertError(history(UNKNOWN_ID), 404, "Not Found");
    }
}
