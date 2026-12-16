package com.viatech.showTalk.IntegrationTests;

import com.viatech.showTalk.DTO.ProgramRequest;
import com.viatech.showTalk.entites.Category;
import com.viatech.showTalk.entites.Program;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

class ProgramIntegrationTest extends BaseIntegrationTest {

    @Test
    void shouldCreateProgramAsModerator() {
        ProgramRequest request = newProgramRequest("New Program");

        int id = given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(request)
                .when()
                .post("/api/programs")
                .then()
                .statusCode(201)
                .body("title", equalTo("New Program"))
                .body("category", equalTo("DEBATE"))
                .body("imageUrl", equalTo(request.imageUrl()))
                .body("status", equalTo("UPCOMING"))
                .body("moderatorId", equalTo(moderatorAId.intValue()))
                .body("moderatorUsername", equalTo(moderatorA.getUsername()))
                .extract().jsonPath().getInt("id");

        assertTrue(programRepository.existsById((long) id));
    }

    @Test
    void shouldRejectCreateWithoutAToken() {
        given()
                .contentType("application/json")
                .body(newProgramRequest("New Program"))
                .when()
                .post("/api/programs")
                .then()
                .statusCode(401);

        assertFalse(programRepository.existsByTitle("New Program"));
    }

    @Test
    void shouldRejectCreateAsRegularUser() {
        given()
                .header("Authorization", "Bearer " + userAToken)
                .contentType("application/json")
                .body(newProgramRequest("New Program"))
                .when()
                .post("/api/programs")
                .then()
                .statusCode(403)
                .contentType("application/json")
                .body("timestamp", notNullValue())
                .body("status", equalTo(403))
                .body("error", equalTo("Forbidden"))
                .body("message", equalTo("Access denied"))
                .body("path", equalTo("/api/programs"));

        assertFalse(programRepository.existsByTitle("New Program"));
    }

    @Test
    void shouldRejectDuplicateTitle() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(newProgramRequest(programA.getTitle()))
                .when()
                .post("/api/programs")
                .then()
                .statusCode(409)
                .body("message", equalTo("A program with this title already exists"));

        assertEquals(2, programRepository.count());
    }

    @Test
    void shouldRejectBlankTitle() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(newProgramRequest(" "))
                .when()
                .post("/api/programs")
                .then()
                .statusCode(400)
                .body("fieldErrors.title", not(empty()));
    }

    @Test
    void shouldRejectMissingCategoryAndTimes() {
        ProgramRequest request = new ProgramRequest("New Program", null, null, null, null, null);

        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(request)
                .when()
                .post("/api/programs")
                .then()
                .statusCode(400)
                .body("fieldErrors.category", not(empty()))
                .body("fieldErrors.startTime", not(empty()))
                .body("fieldErrors.endTime", not(empty()));
    }

    @Test
    void shouldRejectEndTimeBeforeStartTime() {
        Instant now = Instant.now();
        ProgramRequest request = new ProgramRequest(
                "Invalid Schedule", Category.DEBATE, null, null,
                now.plusSeconds(7200), now.plusSeconds(3600));

        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(request)
                .when()
                .post("/api/programs")
                .then()
                .statusCode(400)
                .body("message", equalTo("End time must be after start time"));
    }

    @Test
    void shouldGetProgramWithoutAToken() {
        given()
                .when()
                .get("/api/programs/" + programAId)
                .then()
                .statusCode(200)
                .body("id", equalTo(programAId.intValue()))
                .body("title", equalTo("Program A"))
                .body("status", equalTo("LIVE"));
    }

    @Test
    void shouldReturnNotFoundForMissingProgram() {
        given()
                .when()
                .get("/api/programs/" + Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .body("status", equalTo(404))
                .body("message", equalTo("Program not found"));
    }

    @Test
    void shouldGetProgramsWithPagination() {
        given()
                .queryParam("page", 0)
                .queryParam("size", 1)
                .queryParam("sort", "title,asc")
                .when()
                .get("/api/programs")
                .then()
                .statusCode(200)
                .body("content", hasSize(1))
                .body("content[0].title", equalTo("Program A"))
                .body("totalElements", equalTo(2))
                .body("totalPages", equalTo(2));

        given()
                .queryParam("page", 1)
                .queryParam("size", 1)
                .queryParam("sort", "title,asc")
                .when()
                .get("/api/programs")
                .then()
                .statusCode(200)
                .body("content[0].title", equalTo("Program B"));
    }

    @Test
    void shouldFilterLivePrograms() {
        Instant now = Instant.now();
        saveProgram("Future Program", now.plusSeconds(3600), now.plusSeconds(7200), moderatorA);

        given()
                .queryParam("status", "LIVE")
                .when()
                .get("/api/programs")
                .then()
                .statusCode(200)
                .body("totalElements", equalTo(2))
                .body("content.status", everyItem(equalTo("LIVE")));
    }

    @Test
    void shouldFilterUpcomingPrograms() {
        Instant now = Instant.now();
        saveProgram("Future Program", now.plusSeconds(3600), now.plusSeconds(7200), moderatorA);

        given()
                .queryParam("status", "UPCOMING")
                .when()
                .get("/api/programs")
                .then()
                .statusCode(200)
                .body("content", hasSize(1))
                .body("content[0].title", equalTo("Future Program"))
                .body("content[0].status", equalTo("UPCOMING"));
    }

    @Test
    void shouldFilterArchivedPrograms() {
        Instant now = Instant.now();
        saveProgram("Past Program", now.minusSeconds(7200), now.minusSeconds(3600), moderatorA);

        given()
                .queryParam("status", "ARCHIVED")
                .when()
                .get("/api/programs")
                .then()
                .statusCode(200)
                .body("content", hasSize(1))
                .body("content[0].title", equalTo("Past Program"))
                .body("content[0].status", equalTo("ARCHIVED"));
    }

    @Test
    void shouldUpdateOwnProgram() {
        ProgramRequest request = newProgramRequest("Updated Program");

        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(request)
                .when()
                .put("/api/programs/" + programAId)
                .then()
                .statusCode(200)
                .body("title", equalTo("Updated Program"))
                .body("imageUrl", equalTo(request.imageUrl()))
                .body("category", equalTo("DEBATE"));

        Program saved = programRepository.findById(programAId).orElseThrow();
        assertEquals("Updated Program", saved.getTitle());
        assertEquals(request.imageUrl(), saved.getImageUrl());
    }

    @Test
    void shouldAllowKeepingOwnTitleWhenUpdating() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(newProgramRequest(programA.getTitle()))
                .when()
                .put("/api/programs/" + programAId)
                .then()
                .statusCode(200)
                .body("title", equalTo("Program A"));
    }

    @Test
    void shouldRejectUpdatingToAnotherProgramsTitle() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .contentType("application/json")
                .body(newProgramRequest(programB.getTitle()))
                .when()
                .put("/api/programs/" + programAId)
                .then()
                .statusCode(409);

        assertEquals("Program A", programRepository.findById(programAId).orElseThrow().getTitle());
    }

    @Test
    void shouldRejectUpdatingAnotherModeratorsProgram() {
        // The service returns 404 when this moderator does not own the program.
        given()
                .header("Authorization", "Bearer " + moderatorBToken)
                .contentType("application/json")
                .body(newProgramRequest("Changed Title"))
                .when()
                .put("/api/programs/" + programAId)
                .then()
                .statusCode(403);

        assertEquals("Program A", programRepository.findById(programAId).orElseThrow().getTitle());
    }

    @Test
    void shouldRejectUpdatingAsRegularUser() {
        given()
                .header("Authorization", "Bearer " + userAToken)
                .contentType("application/json")
                .body(newProgramRequest("Changed Title"))
                .when()
                .put("/api/programs/" + programAId)
                .then()
                .statusCode(403);
    }

    @Test
    void shouldDeleteOwnProgramWithItsCommentsAndLikes() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .when()
                .delete("/api/programs/" + programAId)
                .then()
                .statusCode(204);

        assertFalse(programRepository.existsById(programAId));
        assertFalse(commentRepository.existsById(commentAId));
        assertFalse(likeRepository.existsById(likeAId));
        assertTrue(programRepository.existsById(programBId));
        assertTrue(commentRepository.existsById(commentBId));
        assertTrue(likeRepository.existsById(likeBId));
    }

    @Test
    void shouldRejectDeletingAnotherModeratorsProgram() {
        given()
                .header("Authorization", "Bearer " + moderatorBToken)
                .when()
                .delete("/api/programs/" + programAId)
                .then()
                .statusCode(403);

        assertTrue(programRepository.existsById(programAId));
    }

    @Test
    void shouldRejectDeletingAsRegularUser() {
        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .delete("/api/programs/" + programAId)
                .then()
                .statusCode(403);

        assertTrue(programRepository.existsById(programAId));
    }

    @Test
    void shouldReturnNotFoundWhenDeletingMissingProgram() {
        given()
                .header("Authorization", "Bearer " + moderatorAToken)
                .when()
                .delete("/api/programs/" + Long.MAX_VALUE)
                .then()
                .statusCode(404);
    }

    private ProgramRequest newProgramRequest(String title) {
        Instant now = Instant.now();
        return new ProgramRequest(title, Category.DEBATE, "New description",
                "https://example.com/new-program.jpg", now.plusSeconds(3600), now.plusSeconds(7200));
    }
}
