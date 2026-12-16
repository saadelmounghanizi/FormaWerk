package com.formawerk.common;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.*;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

public final class Security {
  public static String secret(String key) {
    String s = System.getenv(key);
    if (s == null || s.length() < 32)
      throw new IllegalStateException(key + " must contain at least 32 characters");
    return s;
  }

  public static String token(long id, String role, long dealership) {
    return Jwts.builder()
        .setSubject("" + id)
        .claim("role", role)
        .claim("dealership", dealership)
        .setIssuedAt(new Date())
        .setExpiration(Date.from(Instant.now().plusSeconds(7200)))
        .signWith(
            Keys.hmacShaKeyFor(secret("FORMAWERK_JWT_SECRET").getBytes(StandardCharsets.UTF_8)))
        .compact();
  }

  public static Claims parse(String token) {
    return parse(token, secret("FORMAWERK_JWT_SECRET").getBytes(StandardCharsets.UTF_8));
  }

  static Claims parse(String token, byte[] key) {
    return Jwts.parserBuilder()
        .setSigningKey(Keys.hmacShaKeyFor(key))
        .build()
        .parseClaimsJws(token)
        .getBody();
  }

  public static String sign(String id, String role, String dealer, String time, String caller) {
    try {
      Mac m = Mac.getInstance("HmacSHA256");
      m.init(
          new SecretKeySpec(
              secret("FORMAWERK_INTERNAL_SECRET").getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
      return Base64.getEncoder()
          .encodeToString(
              m.doFinal(
                  String.join("|", id, role, dealer, time, caller)
                      .getBytes(StandardCharsets.UTF_8)));
    } catch (Exception e) {
      throw new IllegalStateException("Internal identity unavailable");
    }
  }

  public static boolean verify(
      String id, String role, String dealer, String time, String caller, String signature) {
    try {
      return Math.abs(Instant.now().getEpochSecond() - Long.parseLong(time)) < 120
          && MessageDigest.isEqual(
              sign(id, role, dealer, time, caller).getBytes(StandardCharsets.UTF_8),
              signature.getBytes(StandardCharsets.UTF_8));
    } catch (Exception e) {
      return false;
    }
  }
}
