package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.ErrorAssertions.assertErrorShape;
import static com.kakum.lodge.apitests.TestData.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class BookingHistoryEndpointTest extends BaseApiTest {

    @Test
    @DisplayName("HIS-1 A new booking has one CREATED event")
    void aNewBookingHasACreatedEvent() {
        int id = newBooking(newCabin());

        given().when().get("/api/bookings/" + id + "/history").then()
                .statusCode(200)
                .body("bookingId", equalTo(id))
                .body("currentStatus", equalTo("CONFIRMED"))
                .body("events.type", contains("CREATED"));
    }

    @Test
    @DisplayName("HIS-2 History survives cancellation")
    void historySurvivesCancellation() {
        int id = newBooking(newCabin());
        given().when().delete("/api/bookings/" + id).then().statusCode(204);

        given().when().get("/api/bookings/" + id + "/history").then()
                .statusCode(200)
                .body("currentStatus", equalTo("CANCELLED"))
                .body("events.type", contains("CREATED", "CANCELLED"));
    }

    @Test
    @DisplayName("HIS-3 An unknown booking returns 404")
    void anUnknownBookingReturns404() {
        assertErrorShape(given().when().get("/api/bookings/" + UNKNOWN_ID + "/history").then(), 404, "Not Found");
    }
}
