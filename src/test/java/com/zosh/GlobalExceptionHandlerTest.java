package com.zosh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zosh.exception.GlobalExceptionHandler;
import com.zosh.model.Review;
import com.zosh.model.User;

class GlobalExceptionHandlerTest {

    @Test
    void nonNumericPathParameterIsAClientError() {
        MethodArgumentTypeMismatchException exception =
                mock(MethodArgumentTypeMismatchException.class);
        when(exception.getName()).thenReturn("productId");

        ResponseEntity<Map<String, String>> response =
                new GlobalExceptionHandler().handleTypeMismatch(exception);

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals(
                "Invalid value for parameter 'productId'.",
                response.getBody().get("message"));
    }

    @Test
    void userPasswordIsNotSerialized() throws Exception {
        User user = new User();
        user.setEmail("customer@example.com");
        user.setPassword("password-hash");

        String json = new ObjectMapper().writeValueAsString(user);

        assertFalse(json.contains("password"));
        assertFalse(json.contains("password-hash"));
    }

    @Test
    void reviewSerializationDoesNotExposeTheReviewAuthor() throws Exception {
        User author = new User();
        author.setEmail("author@example.com");
        author.setPassword("password-hash");
        Review review = new Review();
        review.setReview("Helpful");
        review.setUser(author);

        String json = new ObjectMapper().writeValueAsString(review);

        assertFalse(json.contains("author@example.com"));
        assertFalse(json.contains("password-hash"));
    }
}
