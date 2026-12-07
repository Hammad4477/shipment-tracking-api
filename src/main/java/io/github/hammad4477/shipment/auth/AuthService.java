package io.github.hammad4477.shipment.auth;

import io.github.hammad4477.shipment.audit.Audited;
import io.github.hammad4477.shipment.common.ConflictException;
import io.github.hammad4477.shipment.common.NotFoundException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokens;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, TokenService tokens) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.tokens = tokens;
    }

    /** Self sign-up always creates a CUSTOMER. Staff roles are granted by an admin. */
    @Transactional
    @Audited(action = "USER_REGISTERED", target = "#result.email()")
    public AuthDtos.UserResponse register(AuthDtos.RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("An account with this email already exists");
        }
        AppUser user = users.save(new AppUser(request.email().toLowerCase(),
                passwordEncoder.encode(request.password()), request.fullName(), Role.CUSTOMER));
        return AuthDtos.UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.TokenResponse login(AuthDtos.LoginRequest request) {
        AppUser user = users.findByEmailIgnoreCase(request.email())
                .filter(u -> passwordEncoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
        return tokens.issue(user);
    }

    @Transactional
    @Audited(action = "USER_ROLE_CHANGED", target = "#userId + ' -> ' + #request.role()")
    public AuthDtos.UserResponse changeRole(Long userId, AuthDtos.ChangeRoleRequest request) {
        AppUser user = users.findById(userId).orElseThrow(() -> new NotFoundException("User " + userId + " was not found"));
        user.setRole(request.role());
        return AuthDtos.UserResponse.from(user);
    }
}
