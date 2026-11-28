package com.hustoj.oj.common.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {
  private final SecretKey key;
  private final Duration tokenTtl;

  public JwtTokenService(
      @Value("${oj.security.jwt-secret}") String secret,
      @Value("${oj.security.token-hours}") long tokenHours) {
    this.key = buildKey(secret);
    this.tokenTtl = Duration.ofHours(tokenHours);
  }

  public String generate(UserPrincipal principal) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(principal.username())
        .claim("uid", principal.id())
        .claim("role", principal.role())
        .claim("realName", principal.realName())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(tokenTtl)))
        .signWith(key)
        .compact();
  }

  public UserPrincipal parse(String token) {
    Claims claims = Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
    Number uid = claims.get("uid", Number.class);
    String role = claims.get("role", String.class);
    String realName = claims.get("realName", String.class);
    return new UserPrincipal(uid.longValue(), claims.getSubject(), role, realName);
  }

  private static SecretKey buildKey(String secret) {
    byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
    if (bytes.length < 32) {
      try {
        bytes = MessageDigest.getInstance("SHA-256").digest(bytes);
      } catch (Exception error) {
        throw new IllegalStateException("Cannot initialize JWT secret", error);
      }
    }
    return Keys.hmacShaKeyFor(bytes);
  }
}

