package com.hotel.loyalty.redemption.client;

import com.hotel.loyalty.redemption.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls identity-service (relaying the caller's token).
 *
 * @since 2.0
 */
@Component
public class IdentityClient {

    private final RestClient restClient;

    public IdentityClient(@Value("${loyalty.services.identity-url}") String baseUrl) {
        this.restClient = RemoteCalls.restClient(baseUrl);
    }

    public IdentityUserDTO getUser(String uid) {
        return RemoteCalls.call("identity-service", () -> restClient.get()
                .uri("/api/users/{uid}", uid)
                .retrieve()
                .body(new ParameterizedTypeReference<Result<IdentityUserDTO>>() { }));
    }
}
