package com.zosh;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.web.server.ResponseStatusException;

import com.zosh.exception.EmailAlreadyExistsException;
import com.zosh.exception.GlobalExceptionHandler;
import com.zosh.model.User;
import com.zosh.request.LoginRequest;
import com.zosh.request.SignupRequest;
import com.zosh.util.EmailNormalizer;

class AuthNormalizationAndErrorHandlingTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void normalizesEmailAcrossAuthModels() {
        String normalized = "user@example.com";
        assertEquals(normalized, EmailNormalizer.normalize("  User@Example.COM  "));

        User user = new User();
        user.setEmail("  User@Example.COM  ");
        assertEquals(normalized, user.getEmail());

        SignupRequest signup = new SignupRequest();
        signup.setEmail("  User@Example.COM  ");
        assertEquals(normalized, signup.getEmail());

        LoginRequest login = new LoginRequest();
        login.setEmail("  User@Example.COM  ");
        assertEquals(normalized, login.getEmail());
    }

    @Test
    void duplicateEmailReturnsConflict() {
        ResponseEntity<Map<String, String>> response =
                exceptionHandler.handleDuplicateEmail(new EmailAlreadyExistsException());

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals(
                "Email is already registered. Please login.",
                response.getBody().get("message")
        );
    }

    @Test
    void unknownUserAndInvalidPasswordReturnUnauthorized() {
        assertUnauthorized(exceptionHandler.handleAuthenticationFailure(
                new UsernameNotFoundException("not disclosed")
        ));
        assertUnauthorized(exceptionHandler.handleAuthenticationFailure(
                new BadCredentialsException("not disclosed")
        ));
    }

    @Test
    void responseStatusExceptionsKeepTheirHttpStatus() {
        ResponseEntity<Map<String, String>> response =
                exceptionHandler.handleResponseStatus(new ResponseStatusException(
                        HttpStatus.CONFLICT, "Payment already completed"));

        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Payment already completed", response.getBody().get("message"));
    }

    private void assertUnauthorized(ResponseEntity<Map<String, String>> response) {
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password", response.getBody().get("message"));
    }
}
