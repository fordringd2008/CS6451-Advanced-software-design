package com.hotel.loyalty.redemption.client;

import com.hotel.loyalty.redemption.common.DownstreamServiceException;
import com.hotel.loyalty.redemption.common.Result;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;
import java.util.function.Supplier;

/**
 * Shared plumbing for calls to other services.
 * <p>
 * Downstream business errors keep their meaning (400 → IllegalArgumentException,
 * 409 → IllegalStateException, 403 → AccessDeniedException), so the existing
 * {@code GlobalExceptionHandler} maps them as before; technical failures
 * become {@link DownstreamServiceException} (502).
 *
 * @since 2.0
 */
public final class RemoteCalls {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(5);

    private RemoteCalls() {
    }

    /** RestClient with timeouts and token relay. */
    public static RestClient restClient(String baseUrl) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(CONNECT_TIMEOUT);
        factory.setReadTimeout(READ_TIMEOUT);
        return RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .requestInterceptor(new BearerTokenRelayInterceptor())
                .build();
    }

    /**
     * Runs a call that returns the standard {@link Result} envelope and unwraps it.
     *
     * @param what  name of the downstream service, for error messages
     * @param call  the HTTP call
     * @return the payload
     */
    public static <T> T call(String what, Supplier<Result<T>> call) {
        Result<T> result;
        try {
            result = call.get();
        } catch (RestClientResponseException e) {
            throw translate(what, e);
        } catch (RestClientException e) {
            throw new DownstreamServiceException(what + " is unavailable: " + e.getMessage(), e);
        }
        if (result == null) {
            throw new DownstreamServiceException(what + " returned an empty response");
        }
        if (result.getCode() == null || result.getCode() != 0) {
            throw new IllegalStateException(result.getMessage());
        }
        return result.getData();
    }

    private static RuntimeException translate(String what, RestClientResponseException e) {
        String message = errorMessage(e);
        int status = e.getStatusCode().value();
        if (status == 400 || status == 404) {
            return new IllegalArgumentException(message);
        }
        if (status == 401 || status == 403) {
            return new AccessDeniedException(message);
        }
        if (status == 409) {
            return new IllegalStateException(message);
        }
        return new DownstreamServiceException(what + " failed (" + status + "): " + message, e);
    }

    private static String errorMessage(RestClientResponseException e) {
        try {
            Result<?> body = e.getResponseBodyAs(Result.class);
            if (body != null && body.getMessage() != null) {
                return body.getMessage();
            }
        } catch (RuntimeException ignored) {
            // body was not a Result envelope; fall back to the status text
        }
        return e.getStatusText();
    }
}
