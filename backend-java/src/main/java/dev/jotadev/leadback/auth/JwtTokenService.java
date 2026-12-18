package dev.jotadev.leadback.auth;

import dev.jotadev.leadback.auth.dto.TokenResponse;
import dev.jotadev.leadback.config.JwtProperties;
import dev.jotadev.leadback.shared.security.AuthenticatedUser;
import dev.jotadev.leadback.user.User;
import dev.jotadev.leadback.user.dto.UserResponse;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final JwtEncoder encoder;
    private final JwtProperties props;
    private final Clock clock;

    public JwtTokenService(JwtEncoder encoder, JwtProperties props, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
    }

    public TokenResponse issueFor(User user) {
        Instant now = Instant.now(clock);
        Instant expiresAt = now.plus(props.expiration());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .subject(user.getId().toString())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(AuthenticatedUser.CLAIM_COMPANY, user.getCompanyId().toString())
                .claim(AuthenticatedUser.CLAIM_ROLE, user.getRole().code())
                .claim(AuthenticatedUser.CLAIM_EMAIL, user.getEmail())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", expiresAt, UserResponse.from(user));
    }
}
