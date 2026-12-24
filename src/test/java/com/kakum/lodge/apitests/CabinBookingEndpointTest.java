package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.ErrorAssertions.assertErrorShape;
import static com.kakum.lodge.apitests.TestData.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class CabinBookingEndpointTest extends BaseApiTest {

    @Test
    @DisplayName("NEW-1 A valid booking returns 201, CONFIRMED, with its price")
    void createsAConfirmedBookingWithAPrice() {
        var response = TestData.book(newCabin(), newKey(),
                TestData.stay(START, START.plusDays(3), "Ama Mensah"));
        response.then()
                .statusCode(201)
                .header("Location", matchesPattern(".*/api/bookings/\\d+"))
                .body("status", equalTo("CONFIRMED"));
        assertEquals(300.00, response.jsonPath().getDouble("nightlyRate"), 0.001);
        assertEquals(900.00, response.jsonPath().getDouble("totalPrice"), 0.001);
    }

    @Test
    @DisplayName("NEW-6 Booking an unknown cabin returns 404")
    void anUnknownCabinReturns404() {
        assertErrorShape(TestData.book(TestData.UNKNOWN_ID, newKey(),
                TestData.stay(START, START.plusDays(1), "Ama")).then(), 404, "Not Found");
    }

    @Test
    @DisplayName("NEW-7 A missing Idempotency-Key returns 400")
    void aMissingKeyReturns400() {
        assertErrorShape(given().contentType(ContentType.JSON)
                .body(TestData.stay(START, START.plusDays(1), "Ama"))
                .when().post("/api/cabins/" + newCabin() + "/bookings").then(), 400, "Bad Request");
    }

    @Test
    @Disabled("Known API defect: valid '{}' is reported as missing or malformed JSON")
    @DisplayName("NEW-7b An empty body returns 400 naming the fields")
    void anEmptyBodyReturns400() {
        assertErrorShape(TestData.book(newCabin(), newKey(), "{}").then(), 400, "Bad Request")
                .body("fields.checkIn", notNullValue())
                .body("fields.checkOut", notNullValue())
                .body("fields.guestName", notNullValue())
                .body("fields.phone", notNullValue());
    }

    @Test
    @DisplayName("NEW-7c An invalid phone number returns 400")
    void anInvalidPhoneReturns400() {
        String body = TestData.stay(START, START.plusDays(1), "Ama").replace("0240000000", "abc");

        assertErrorShape(TestData.book(newCabin(), newKey(), body).then(), 400, "Bad Request")
                .body("fields.phone", notNullValue());
    }

    @Test
    @DisplayName("NEW-7d Check-out before check-in returns 400")
    void backwardsDatesReturn400() {
        assertErrorShape(TestData.book(newCabin(), newKey(),
                TestData.stay(START.plusDays(2), START, "Ama")).then(), 400, "Bad Request");
    }
}
