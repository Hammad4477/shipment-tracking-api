package io.github.hammad4477.shipment.auth;

import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

/** The caller, as read from the validated JWT. */
public record CurrentUser(Long id, String email, Role role) {

    public static CurrentUser from(Authentication authentication) {
        JwtAuthenticationToken token = (JwtAuthenticationToken) authentication;
        Number uid = token.getToken().getClaim("uid");
        return new CurrentUser(uid.longValue(), token.getName(), Role.valueOf(token.getToken().getClaimAsString("role")));
    }

    public boolean isStaff() {
        return role == Role.AGENT || role == Role.ADMIN;
    }
}
