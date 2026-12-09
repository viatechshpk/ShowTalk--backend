package com.viatech.showTalk.IntegrationTests;

import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

class LikeIntegrationTest extends BaseIntegrationTest {

    @Test
    void shouldLikeComment() {
        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(201)
                .body("id", equalTo(commentAId.intValue()))
                .body("author", equalTo(userAId.intValue()))
                .body("programId", equalTo(programAId.intValue()))
                .body("text", equalTo("Comment A"))
                .body("likeCount", equalTo(2))
                .body("likedByMe", equalTo(true));

        assertTrue(likeRepository.existsByCommentIdAndUser_Id(commentAId, userAId));
        assertEquals(2, likeRepository.countByComment(commentA));
    }

    @Test
    void shouldUnlikeOnlyTheCurrentUsersLike() {
        // User B already likes this comment. Add User A's like, then toggle
        // User B's like off.
        saveLike(commentA, userA);

        given()
                .header("Authorization", "Bearer " + userBToken)
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(201)
                .body("id", equalTo(commentAId.intValue()))
                .body("likeCount", equalTo(1))
                .body("likedByMe", equalTo(false));

        assertFalse(likeRepository.existsById(likeAId));
        assertTrue(likeRepository.existsByCommentIdAndUser_Id(commentAId, userAId));
        assertTrue(likeRepository.existsById(likeBId));
        assertEquals(1, likeRepository.countByComment(commentA));
    }

    @Test
    void shouldToggleLikeUnlikeAndLikeAgain() {
        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(201)
                .body("likeCount", equalTo(2))
                .body("likedByMe", equalTo(true));

        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(201)
                .body("likeCount", equalTo(1))
                .body("likedByMe", equalTo(false));

        assertFalse(likeRepository.existsByCommentIdAndUser_Id(commentAId, userAId));

        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(201)
                .body("likeCount", equalTo(2))
                .body("likedByMe", equalTo(true));

        assertEquals(2, likeRepository.countByComment(commentA));
    }

    @Test
    void shouldReturnNotFoundForMissingComment() {
        long countBefore = likeRepository.count();

        given()
                .header("Authorization", "Bearer " + userAToken)
                .when()
                .post("/api/comments/{id}/likes", Long.MAX_VALUE)
                .then()
                .statusCode(404)
                .contentType("application/json")
                .body("status", equalTo(404))
                .body("error", equalTo("Not Found"))
                .body("message", equalTo("comment not found"))
                .body("timestamp", notNullValue())
                .body("path", equalTo("/api/comments/" + Long.MAX_VALUE + "/likes"));

        assertEquals(countBefore, likeRepository.count());
    }

    @Test
    void shouldRejectLikeWithInvalidToken() {
        long countBefore = likeRepository.count();

        given()
                .header("Authorization", "Bearer invalid-token")
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", containsString("Bearer"))
                .body(isEmptyString());

        assertEquals(countBefore, likeRepository.count());
    }

    @Test
    void shouldRejectLikeWithoutToken() {
        long countBefore = likeRepository.count();

        given()
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(401)
                .header("WWW-Authenticate", containsString("Bearer"))
                .body(isEmptyString());

        assertEquals(countBefore, likeRepository.count());
    }

    @Test
    void shouldRejectInvalidTokenWithoutRemovingLike() {
        given()
                .header("Authorization", "Bearer invalid-token")
                .when()
                .post("/api/comments/{id}/likes", commentAId)
                .then()
                .statusCode(401)
                .body(isEmptyString());

        assertTrue(likeRepository.existsById(likeAId));
    }
}