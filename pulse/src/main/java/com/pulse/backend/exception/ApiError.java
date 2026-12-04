package com.pulse.backend.exception;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Uniform error body of the API (docs/api-conventions.md). */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(String code, String message, List<FieldError> fields) {

    public ApiError(String code, String message) {
        this(code, message, null);
    }

    public record FieldError(String field, String message) {
    }
}
