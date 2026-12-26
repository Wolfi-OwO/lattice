package {{javaPackage}}.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.UnsupportedJwtException;
import io.jsonwebtoken.io.CompressionAlgorithm;
import io.jsonwebtoken.security.Keys;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final SecretKey key;
    private final Duration expiry;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiry}") Duration expiry) {
        /*
         * HS256 requires >= 256 bits of key material; a short secret throws here
         * at startup rather than failing on the first login.
         */
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expiry = expiry;
    }

    public String issue(String subject, String role) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(subject)
                .claim("role", role)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(expiry)))
                .signWith(key)
                .compact();
    }

    /** Throws JwtException if the token is malformed, expired or badly signed. */
    public Claims parse(String token) {
        /*
         * Compressed tokens are refused: this service never issues them, and jjwt inflates them
         * without a size limit (GHSA-j78m-9g88-c867, no patched release), so a small token could
         * exhaust the heap.
         */
        return Jwts.parser()
                .zip().add(new Refused("DEF")).add(new Refused("GZIP")).and()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /** Takes the place of a built-in algorithm: jjwt does not accept an empty list. */
    private record Refused(String getId) implements CompressionAlgorithm {

        @Override
        public OutputStream compress(OutputStream out) {
            throw new UnsupportedJwtException("Compressed tokens are not issued here.");
        }

        @Override
        public InputStream decompress(InputStream in) {
            throw new UnsupportedJwtException("Compressed tokens are not accepted.");
        }
    }
}
