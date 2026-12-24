package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.ErrorAssertions.assertErrorShape;
import static com.kakum.lodge.apitests.TestData.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AvailabilityEndpointTest extends BaseApiTest {

    private static io.restassured.response.Response check(int cabin, Object from, Object to) {
        return given().queryParam("from", from.toString()).queryParam("to", to.toString())
                .when().get("/api/cabins/" + cabin + "/availability");
    }

    @Test
    @DisplayName("AVL-1 A free range is available and quoted")
    void aFreeRangeIsAvailable() {
        var response = check(newCabin(), START, START.plusDays(3));
        response.then().statusCode(200)
                .body("available", equalTo(true))
                .body("bookedRanges", empty());
        assertEquals(900.00, response.jsonPath().getDouble("quote.totalPrice"), 0.001);
    }

    @Test
    @DisplayName("AVL-2 A clashing range is not available and lists the booked dates")
    void aClashingRangeIsNotAvailable() {
        int cabin = newCabin();
        TestData.newBooking(cabin);

        check(cabin, START.plusDays(1), START.plusDays(2)).then().statusCode(200)
                .body("available", equalTo(false))
                .body("bookedRanges[0].checkIn", equalTo(START.toString()))
                .body("bookedRanges[0].checkOut", equalTo(START.plusDays(3).toString()));
    }

    @Test
    @DisplayName("AVL-3 Backwards dates return 400")
    void backwardsDatesReturn400() {
        assertErrorShape(check(newCabin(), START.plusDays(2), START).then(), 400, "Bad Request");
    }

    @Test
    @DisplayName("AVL-4 A badly formatted date returns 400")
    void aBadDateReturns400() {
        assertErrorShape(check(newCabin(), "tomorrow", START).then(), 400, "Bad Request");
    }

    @Test
    @DisplayName("AVL-5 A missing date returns 400")
    void aMissingDateReturns400() {
        assertErrorShape(given().queryParam("from", START.toString())
                .when().get("/api/cabins/" + newCabin() + "/availability").then(), 400, "Bad Request");
    }

    @Test
    @DisplayName("AVL-6 An unknown cabin returns 404")
    void anUnknownCabinReturns404() {
        assertErrorShape(check(TestData.UNKNOWN_ID, START, START.plusDays(1)).then(), 404, "Not Found");
    }
}
