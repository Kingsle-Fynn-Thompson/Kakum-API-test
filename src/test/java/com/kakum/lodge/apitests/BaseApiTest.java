package com.kakum.lodge.apitests;

import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeAll;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;

/**
 * Shared setup. Every test creates its own cabin (and booking), so tests can run
 * in any order, any number of times, against the same running API.
 */
abstract class BaseApiTest {

    static final long UNKNOWN_ID = 999999;
    static final LocalDate CHECK_IN = LocalDate.now().plusDays(60);
    static final LocalDate CHECK_OUT = CHECK_IN.plusDays(3);
    static final double RATE = 300.00;

    @BeforeAll
    static void configure() {
        RestAssured.baseURI = System.getProperty("baseUrl",
                System.getenv().getOrDefault("BASE_URL", "http://localhost:8080"));
        // Attaches each request and response to the Allure report.
        RestAssured.replaceFiltersWith(new AllureRestAssured());
    }

    static Map<String, Object> cabin(String name, int sleeps, double rate) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("sleeps", sleeps);
        body.put("nightlyRate", rate);
        return body;
    }

    /** Body for POST /api/cabins/{cabinId}/bookings. */
    static Map<String, Object> stay(LocalDate from, LocalDate to) {
        Map<String, Object> body = new HashMap<>();
        body.put("checkIn", from.toString());
        body.put("checkOut", to.toString());
        body.put("guests", 2);
        body.put("guestName", "Ama Mensah");
        body.put("phone", "0241234567");
        return body;
    }

    /** Body for the older POST and PUT /api/bookings, which carry cabinId. */
    static Map<String, Object> booking(long cabinId, LocalDate from, LocalDate to) {
        Map<String, Object> body = stay(from, to);
        body.put("cabinId", cabinId);
        return body;
    }

    static int newCabin() {
        return given().contentType(ContentType.JSON).body(cabin("Test Cabin", 4, RATE))
                .when().post("/api/cabins")
                .then().statusCode(201)
                .extract().path("id");
    }

    static String newKey() {
        return UUID.randomUUID().toString();
    }

    static Response book(long cabinId, String key, Map<String, Object> body) {
        return given().contentType(ContentType.JSON).header("Idempotency-Key", key).body(body)
                .when().post("/api/cabins/{id}/bookings", cabinId);
    }

    static int newBooking(int cabinId) {
        return book(cabinId, newKey(), stay(CHECK_IN, CHECK_OUT))
                .then().statusCode(201)
                .extract().path("id");
    }

    /** Status, content type and response schema. Extra fields are allowed on purpose. */
    static ValidatableResponse assertContract(Response response, int status, String schema) {
        return response.then()
                .statusCode(status)
                .contentType(ContentType.JSON)
                .body(matchesJsonSchemaInClasspath("schemas/" + schema + ".json"));
    }

    static ValidatableResponse assertError(Response response, int status, String reason) {
        return assertContract(response, status, "error")
                .body("status", equalTo(status))
                .body("error", equalTo(reason))
                .body("message", not(emptyOrNullString()));
    }
}
