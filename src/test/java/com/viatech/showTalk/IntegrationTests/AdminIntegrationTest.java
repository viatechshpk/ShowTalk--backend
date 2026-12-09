package com.viatech.showTalk.IntegrationTests;

import com.viatech.showTalk.DTO.ProgramRequest;
import com.viatech.showTalk.entites.Category;
import com.viatech.showTalk.entites.Role;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminIntegrationTest extends BaseIntegrationTest {

    @Test
    void shouldListUsersAsAdmin() {
        given().header("Authorization", "Bearer " + adminToken)
                .queryParam("size", 2)
                .when().get("/api/admin/users")
                .then().statusCode(200)
                .body("content", hasSize(2))
                .body("totalElements", equalTo(5))
                .body("content[0]", not(hasKey("password")))
                .body("content[0]", not(hasKey("passwordHash")));
    }

    @Test
    void shouldPromoteUserAndAllowProgramCreationAfterLogin() {
        given().header("Authorization", "Bearer " + adminToken)
                .when().put("/api/admin/users/{id}/moderator", userAId)
                .then().statusCode(200).body("role", equalTo("MODERATOR"));

        assertEquals(Role.MODERATOR, userRepository.findById(userAId).orElseThrow().getRole());

        String moderatorToken = getToken(userA.getEmail(), PASSWORD);
        Instant now = Instant.now();
        ProgramRequest request = new ProgramRequest("New moderator program", Category.DEBATE,
                "Test", null, now.plusSeconds(3600), now.plusSeconds(7200));
        given().header("Authorization", "Bearer " + moderatorToken)
                .contentType("application/json").body(request)
                .when().post("/api/programs")
                .then().statusCode(201).body("moderatorId", equalTo(userAId.intValue()));
    }

    @Test
    void shouldPreventUserFromPromotingThemselves() {
        given().header("Authorization", "Bearer " + userAToken)
                .when().put("/api/admin/users/{id}/moderator", userAId)
                .then().statusCode(403);

        assertEquals(Role.USER, userRepository.findById(userAId).orElseThrow().getRole());
    }

    @Test
    void shouldNotDemoteAdmin() {
        given().header("Authorization", "Bearer " + adminToken)
                .when().put("/api/admin/users/{id}/moderator", admin.getId())
                .then().statusCode(400);

        assertEquals(Role.ADMIN, userRepository.findById(admin.getId()).orElseThrow().getRole());
    }
}
