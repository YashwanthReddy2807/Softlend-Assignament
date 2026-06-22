package com.softlend.backend.exception;

/**
 * Every error in the API renders as this exact shape:
 * { "error": "...", "code": "SNAKE_CASE_CODE" }
 */
public record ErrorResponse(String error, String code) {
}
