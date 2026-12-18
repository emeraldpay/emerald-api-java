package io.emeraldpay.impl;

import io.grpc.Metadata;

/**
 * Credentials with a JWT that was obtained elsewhere, such as the JWT a service received from its own caller. Sent as
 * <code>authorization: Bearer &lt;jwt&gt;</code>, the same way as the JWT {@link TokenCredentials} gets from the Auth API.
 * <p>
 * The JWT is fixed and is not refreshed. When it expires, the server refuses the call.
 */
public class JwtCredentials implements MetadataHandler {

    private static final Metadata.Key<String> AUTHORIZATION = Metadata.Key.of("authorization", Metadata.ASCII_STRING_MARSHALLER);

    private final String jwt;

    /**
     * @param jwt the JWT itself, without the <code>Bearer </code> prefix
     */
    public JwtCredentials(String jwt) {
        if (jwt == null || jwt.isEmpty()) {
            throw new IllegalArgumentException("JWT cannot be empty");
        }
        this.jwt = jwt;
    }

    public String getJwt() {
        return jwt;
    }

    /**
     * Always ready: there is nothing to get or refresh, and the server is the one to check the expiration.
     */
    @Override
    public boolean isReady() {
        return true;
    }

    @Override
    public void request(AuthHolder caller) {
    }

    @Override
    public void accept(Metadata metadata) {
        metadata.put(AUTHORIZATION, "Bearer " + jwt);
    }
}
