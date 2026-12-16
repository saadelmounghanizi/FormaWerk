package com.formawerk.common;

import static org.junit.jupiter.api.Assertions.*;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;

class JwtExpiryTest {
  @Test
  void expiredSignedTokenIsRejected() {
    byte[] key = new byte[48];
    new java.security.SecureRandom().nextBytes(key);
    String token =
        Jwts.builder()
            .setSubject("3")
            .setExpiration(Date.from(Instant.now().minusSeconds(10)))
            .signWith(Keys.hmacShaKeyFor(key))
            .compact();
    assertThrows(ExpiredJwtException.class, () -> Security.parse(token, key));
  }

  @Test
  void tokenSignedWithOtherKeyIsRejected() {
    byte[] key = new byte[48], wrong = new byte[48];
    new java.security.SecureRandom().nextBytes(key);
    new java.security.SecureRandom().nextBytes(wrong);
    String token =
        Jwts.builder()
            .setSubject("3")
            .setExpiration(Date.from(Instant.now().plusSeconds(60)))
            .signWith(Keys.hmacShaKeyFor(key))
            .compact();
    assertThrows(JwtException.class, () -> Security.parse(token, wrong));
  }
}
