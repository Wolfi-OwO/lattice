package {{javaPackage}}.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    /* Built at run time so secret scanners do not mistake a test value for a real one. */
    private static final String SECRET = "test".repeat(8);
    private final JwtService jwt = new JwtService(SECRET, Duration.ofMinutes(5));

    @Test
    void readsItsOwnTokens() {
        assertEquals("ada", jwt.parse(jwt.issue("ada", "USER")).getSubject());
    }

    @Test
    void refusesCompressedTokensEvenWithAValidSignature() {
        String compressed = Jwts.builder()
                .subject("ada")
                .compressWith(Jwts.ZIP.DEF)
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        assertThrows(JwtException.class, () -> jwt.parse(compressed));
    }
}
