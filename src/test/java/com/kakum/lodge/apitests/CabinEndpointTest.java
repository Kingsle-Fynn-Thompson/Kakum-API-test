package com.kakum.lodge.apitests;

import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@DisplayName("Cabin endpoints")
class CabinEndpointTest extends BaseApiTest {

    private static Response post(Object body) {
        return given().contentType(ContentType.JSON).body(body).when().post("/api/cabins");
    }

    private static Response put(long id, Object body) {
        return given().contentType(ContentType.JSON).body(body).when().put("/api/cabins/{id}", id);
    }

    @Test
    @DisplayName("CAB-1 lists cabins")
    void listsCabins() {
        int id = newCabin();
        assertContract(given().when().get("/api/cabins"), 200, "cabin-list")
                .body("id", hasItem(id));
    }

    @Test
    @DisplayName("CAB-2 returns one cabin")
    void getsACabin() {
        int id = newCabin();
        assertContract(given().when().get("/api/cabins/{id}", id), 200, "cabin")
                .body("id", equalTo(id))
                .body("name", equalTo("Test Cabin"))
                .body("sleeps", equalTo(4))
                .body("nightlyRate", equalTo(300.0f));
    }

    @Test
    @DisplayName("CAB-3 unknown cabin is 404")
    void unknownCabin() {
        assertError(given().when().get("/api/cabins/{id}", UNKNOWN_ID), 404, "Not Found");
    }

    @Test
    @DisplayName("CAB-4 creates a cabin with a Location header")
    void createsACabin() {
        Response response = post(cabin("River View", 6, 450.00));
        int id = response.path("id");
        assertContract(response, 201, "cabin")
                .header("Location", endsWith("/api/cabins/" + id))
                .body("name", equalTo("River View"))
                .body("sleeps", equalTo(6))
                .body("nightlyRate", equalTo(450.0f));
    }

    @Test
    @DisplayName("CAB-5 invalid cabin is 400 naming each bad field")
    void rejectsAnInvalidCabin() {
        assertError(post(cabin("", 0, -5)), 400, "Bad Request")
                .body("fields", hasKey("name"))
                .body("fields", hasKey("sleeps"))
                .body("fields", hasKey("nightlyRate"));
    }

    @Test
    @DisplayName("CAB-6 malformed JSON is 400")
    void rejectsMalformedJson() {
        assertError(post("{ not json"), 400, "Bad Request");
    }

    @Test
    @DisplayName("CAB-7 updates a cabin and stores the change")
    void updatesACabin() {
        int id = newCabin();
        Map<String, Object> change = cabin("Renamed", 6, 500.00);
        assertContract(put(id, change), 200, "cabin").body("name", equalTo("Renamed"));
        assertContract(given().when().get("/api/cabins/{id}", id), 200, "cabin")
                .body("name", equalTo("Renamed"))
                .body("sleeps", equalTo(6))
                .body("nightlyRate", equalTo(500.0f));
    }

    @Test
    @DisplayName("CAB-8 invalid update is 400")
    void rejectsAnInvalidUpdate() {
        assertError(put(newCabin(), cabin("", 0, -5)), 400, "Bad Request")
                .body("fields", hasKey("name"));
    }

    @Test
    @DisplayName("CAB-9 updating an unknown cabin is 404")
    void updatingUnknownCabin() {
        assertError(put(UNKNOWN_ID, cabin("Ghost", 2, 100)), 404, "Not Found");
    }

    @Test
    @DisplayName("CAB-10 deletes a cabin")
    void deletesACabin() {
        int id = newCabin();
        given().when().delete("/api/cabins/{id}", id).then().statusCode(204).body(emptyString());
        assertError(given().when().get("/api/cabins/{id}", id), 404, "Not Found");
    }

    @Test
    @DisplayName("CAB-11 deleting an unknown cabin is 404")
    void deletingUnknownCabin() {
        assertError(given().when().delete("/api/cabins/{id}", UNKNOWN_ID), 404, "Not Found");
    }

    @Test
    @DisplayName("CAB-12 a non-numeric id is 400")
    void nonNumericId() {
        assertError(given().when().get("/api/cabins/abc"), 400, "Bad Request");
    }
}
