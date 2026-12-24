package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.kakum.lodge.apitests.ErrorAssertions.assertErrorShape;
import static com.kakum.lodge.apitests.TestData.*;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.hamcrest.MatcherAssert.assertThat;

class ContractTest extends BaseApiTest {

    @Test
    @DisplayName("CON-1 Cabin responses match the OpenAPI spec")
    void cabinResponsesMatchTheSpec() {
        int id = newCabin();

        given().when().get("/api/cabins").then().statusCode(200).body(Contract.listOf("CabinResponse"));
        given().when().get("/api/cabins/" + id).then().statusCode(200).body(Contract.schema("CabinResponse"));
    }

    @Test
    @DisplayName("CON-2 Booking responses match the OpenAPI spec")
    void bookingResponsesMatchTheSpec() {
        int cabin = newCabin();
        TestData.book(cabin, newKey(), TestData.stay(START, START.plusDays(2), "Ama Mensah")).then()
                .statusCode(201).body(Contract.schema("BookingResponse"));
        legacyBook(cabin, START.plusDays(10), START.plusDays(12), "Yaw Asante").then()
                .statusCode(201).body(Contract.schema("BookingResponse"));

        given().queryParam("cabinId", cabin).when().get("/api/bookings").then()
                .statusCode(200).body(Contract.listOf("BookingResponse"));
    }

    @Test
    @DisplayName("CON-3 The availability response matches the OpenAPI spec")
    void availabilityMatchesTheSpec() {
        int cabin = newCabin();
        newBooking(cabin);

        given().queryParam("from", START.toString()).queryParam("to", START.plusDays(1).toString())
                .when().get("/api/cabins/" + cabin + "/availability").then()
                .statusCode(200).body(Contract.schema("AvailabilityResponse"));
    }

    @Test
    @DisplayName("CON-4 The history response matches the OpenAPI spec")
    void historyMatchesTheSpec() {
        int id = newBooking(newCabin());

        given().when().get("/api/bookings/" + id + "/history").then()
                .statusCode(200).body(Contract.schema("BookingHistoryResponse"));
    }

    @Test
    @DisplayName("CON-5 The contract check rejects a wrong body")
    void theContractCheckRejectsAWrongBody() {
        assertThat("a text id must not pass", !Contract.schema("CabinResponse").matches("{\"id\":\"one\"}"));
    }
}
