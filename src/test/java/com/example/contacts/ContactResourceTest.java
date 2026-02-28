package com.example.contacts;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;

@QuarkusTest
class ContactResourceTest {
    @Inject
    ContactRepository repository;

    @BeforeEach
    void setUp() {
        repository.initializeSchema();
        for (Contact contact : repository.findAll()) {
            repository.delete(contact.getId());
        }
    }

    @Test
    void createAndFetchContact() {
        int id = given()
                .contentType("application/json")
                .body(sampleContact("Ada", "Lovelace"))
                .when()
                .post("/contacts")
                .then()
                .statusCode(201)
                .body("firstName", equalTo("Ada"))
                .body("lastName", equalTo("Lovelace"))
                .extract()
                .path("id");

        given()
                .when()
                .get("/contacts/{id}", id)
                .then()
                .statusCode(200)
                .body("id", equalTo(id))
                .body("email", equalTo("ada.lovelace@example.com"));
    }

    @Test
    void listContacts() {
        given().contentType("application/json").body(sampleContact("Ada", "Lovelace")).when().post("/contacts").then().statusCode(201);
        given().contentType("application/json").body(sampleContact("Grace", "Hopper")).when().post("/contacts").then().statusCode(201);

        given()
                .when()
                .get("/contacts")
                .then()
                .statusCode(200)
                .body("$", hasSize(2));
    }

    @Test
    void updateContact() {
        int id = given()
                .contentType("application/json")
                .body(sampleContact("Alan", "Turing"))
                .when()
                .post("/contacts")
                .then()
                .statusCode(201)
                .extract()
                .path("id");

        Map<String, Object> updated = sampleContact("Alan", "Turing");
        updated.put("city", "Princeton");
        updated.put("phone", "555-0199");

        given()
                .contentType("application/json")
                .body(updated)
                .when()
                .put("/contacts/{id}", id)
                .then()
                .statusCode(200)
                .body("city", equalTo("Princeton"))
                .body("phone", equalTo("555-0199"));
    }

    @Test
    void deleteContact() {
        int id = given()
                .contentType("application/json")
                .body(sampleContact("Katherine", "Johnson"))
                .when()
                .post("/contacts")
                .then()
                .statusCode(201)
                .extract()
                .path("id");

        given()
                .when()
                .delete("/contacts/{id}", id)
                .then()
                .statusCode(204);

        given()
                .when()
                .get("/contacts/{id}", id)
                .then()
                .statusCode(404);
    }

    private static Map<String, Object> sampleContact(String firstName, String lastName) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("firstName", firstName);
        payload.put("lastName", lastName);
        payload.put("email", firstName.toLowerCase() + "." + lastName.toLowerCase() + "@example.com");
        payload.put("address1", "100 Main St");
        payload.put("address2", "Suite 200");
        payload.put("city", "Arlington");
        payload.put("state", "VA");
        payload.put("zip", "22201");
        payload.put("country", "US");
        payload.put("phone", "555-0100");
        return payload;
    }
}
