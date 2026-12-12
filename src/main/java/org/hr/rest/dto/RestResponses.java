package org.hr.rest.dto;

import java.time.Instant;
import java.util.Set;

/** DTO-uri comune pentru raspunsurile REST (identificatori, stari, contoare si erori). */
public final class RestResponses {
    private RestResponses() {
    }

    public record IdResponse(Long id) {
    }

    public record StatusResponse(String status) {
    }

    public record CountResponse(int count) {
    }

    public record ApiErrorResponse(int status, String error, String message,
                                   Set<String> violations, Instant timestamp) {
    }
}
