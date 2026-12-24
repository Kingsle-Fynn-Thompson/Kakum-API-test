package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.time.LocalDate;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/** Every test makes its own cabin, so bookings from different tests or runs can never clash. */
final class TestData {

    static final LocalDate START = LocalDate.now().plusDays(30);
    static final int UNKNOWN_ID = 999999;

    private TestData() {}

    static int newCabin() {
        return given().contentType(ContentType.JSON)
                .body("""
                        {"name":"Test Cabin","sleeps":4,"nightlyRate":300.00}
                        """)
                .when().post("/api/cabins")
                .then().statusCode(201).extract().path("id");
    }

    static String newKey() {
        return UUID.randomUUID().toString();
    }

    static String stay(LocalDate from, LocalDate to, String guest) {
        return """
                {"checkIn":"%s","checkOut":"%s","guests":2,"guestName":"%s","phone":"0240000000"}
                """.formatted(from, to, guest);
    }

    static String legacyStay(int cabinId, LocalDate from, LocalDate to, String guest) {
        return """
                {"cabinId":%d,"checkIn":"%s","checkOut":"%s","guests":2,"guestName":"%s","phone":"0240000000"}
                """.formatted(cabinId, from, to, guest);
    }

    /** The retry-safe endpoint. Returns the raw response so each test decides what to expect. */
    static Response book(int cabinId, String key, String body) {
        return given().contentType(ContentType.JSON).header("Idempotency-Key", key).body(body)
                .when().post("/api/cabins/" + cabinId + "/bookings");
    }

    static int newBooking(int cabinId) {
        return book(cabinId, newKey(), stay(START, START.plusDays(3), "Ama Mensah"))
                .then().statusCode(201).extract().path("id");
    }

    static Response legacyBook(int cabinId, LocalDate from, LocalDate to, String guest) {
        return given().contentType(ContentType.JSON).body(legacyStay(cabinId, from, to, guest))
                .when().post("/api/bookings");
    }
}
