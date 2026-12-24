package com.kakum.lodge.apitests;

import io.qameta.allure.restassured.AllureRestAssured;
import io.qameta.allure.Allure;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.response.ValidatableResponse;
import org.junit.jupiter.api.BeforeAll;
import org.hamcrest.Matcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;

/**
 * Shared setup. Every test creates its own cabin (and booking), so tests can run
 * in any order, any number of times, against the same running API.
 */
abstract class BaseApiTest {

    static final String CABIN_NAME = "Test Cabin";
    static final String GUEST_NAME = "Ama Mensah";
    static final String PHONE = "0241234567";
    static final String BAD_PHONE = "abc";
    static final long UNKNOWN_ID = 999999;
    static final LocalDate CHECK_IN = LocalDate.now().plusDays(60);
    static final LocalDate CHECK_OUT = CHECK_IN.plusDays(3);
    static final double RATE = 300.00;

    private static final String DEFAULT_BASE_URL = loadDefaultBaseUrl();

    static {
        RestAssured.baseURI = System.getProperty("baseUrl",
                System.getenv().getOrDefault("BASE_URL", DEFAULT_BASE_URL));
        RestAssured.replaceFiltersWith(new AllureRestAssured());
    }

    @BeforeAll
    static void configure() {
        Allure.parameter("baseUrl", RestAssured.baseURI);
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
        body.put("guestName", GUEST_NAME);
        body.put("phone", PHONE);
        return body;
    }

    /** Body for the older POST and PUT /api/bookings, which carry cabinId. */
    static Map<String, Object> booking(long cabinId, LocalDate from, LocalDate to) {
        Map<String, Object> body = stay(from, to);
        body.put("cabinId", cabinId);
        return body;
    }

    static String legacyStay(long cabinId, LocalDate from, LocalDate to, String guest) {
        return """
                {"cabinId":%d,"checkIn":"%s","checkOut":"%s","guests":2,"guestName":"%s","phone":"%s"}
                """.formatted(cabinId, from, to, guest, PHONE);
    }

    static int newCabin() {
        return given().contentType(ContentType.JSON).body(cabin(CABIN_NAME, 4, RATE))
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

    static Response book(long cabinId, String key, String body) {
        return given().contentType(ContentType.JSON).header("Idempotency-Key", key).body(body)
                .when().post("/api/cabins/{id}/bookings", cabinId);
    }

    static Response legacyBook(long cabinId, LocalDate from, LocalDate to, String guest) {
        return given().contentType(ContentType.JSON).body(legacyStay(cabinId, from, to, guest))
                .when().post("/api/bookings");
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
                .body(contractMatcher(schema));
    }

    static ValidatableResponse assertError(Response response, int status, String reason) {
        return assertContract(response, status, "error")
                .body("status", equalTo(status))
                .body("error", equalTo(reason))
                .body("message", not(emptyOrNullString()));
    }

    private static Matcher<?> contractMatcher(String schema) {
        return switch (schema) {
            case "booking" -> Contract.schema("BookingResponse");
            case "booking-list" -> Contract.listOf("BookingResponse");
            case "cabin" -> Contract.schema("CabinResponse");
            case "cabin-list" -> Contract.listOf("CabinResponse");
            case "availability" -> Contract.schema("AvailabilityResponse");
            case "history" -> Contract.schema("BookingHistoryResponse");
            case "error" -> Contract.schema("ApiError");
            default -> throw new IllegalArgumentException("Unknown contract schema: " + schema);
        };
    }

    private static String loadDefaultBaseUrl() {
        try (InputStream input = BaseApiTest.class.getResourceAsStream("/test.properties")) {
            Properties properties = new Properties();
            properties.load(input);
            return properties.getProperty("baseUrl");
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load test.properties", e);
        }
    }
}
