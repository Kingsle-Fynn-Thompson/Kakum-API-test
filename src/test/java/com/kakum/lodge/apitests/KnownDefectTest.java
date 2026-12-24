package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.TestData.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/**
 * The original booking endpoints do not check for overlapping dates. The API's code is out of bounds
 * for this lab, so these tests state the expected behaviour and are disabled until the API is fixed.
 * Remove @Disabled to see them fail.
 */
@Disabled("Known API defect: the original booking endpoints allow double booking")
class KnownDefectTest extends BaseApiTest {

    @Test
    @DisplayName("DEF-1 POST /api/bookings should reject overlapping dates")
    void theOriginalCreateShouldRejectAnOverlap() {
        int cabin = newCabin();
        newBooking(cabin);

        legacyBook(cabin, START.plusDays(1), START.plusDays(2), "Second Guest").then().statusCode(409);
    }

    @Test
    @DisplayName("DEF-2 PUT /api/bookings/{id} should reject moving onto booked dates")
    void anUpdateShouldRejectAnOverlap() {
        int cabin = newCabin();
        newBooking(cabin);
        int other = legacyBook(cabin, START.plusDays(10), START.plusDays(12), "Second Guest")
                .then().statusCode(201).extract().path("id");

        given().contentType(ContentType.JSON)
                .body(legacyStay(cabin, START, START.plusDays(2), "Second Guest"))
                .when().put("/api/bookings/" + other).then().statusCode(409);
    }
}
