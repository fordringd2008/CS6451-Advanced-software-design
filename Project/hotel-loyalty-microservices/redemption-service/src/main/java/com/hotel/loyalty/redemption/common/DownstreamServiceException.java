package com.hotel.loyalty.redemption.common;

/**
 * A call to another microservice failed for a technical reason
 * (unreachable, timeout, 5xx). Mapped to HTTP 502 by {@link GlobalExceptionHandler}.
 *
 * @since 2.0
 */
public class DownstreamServiceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DownstreamServiceException(String message) {
        super(message);
    }

    public DownstreamServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
