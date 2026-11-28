package com.collegedaddy.service;

import com.collegedaddy.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import java.util.*;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

  private final UserRepository users;
  private final PasswordEncoder passwords;
  private final SecretKey key;
  private final long ttl;

  public AuthService(
    UserRepository u,
    PasswordEncoder p,
    SecretKey k,
    @Value("${app.jwt.expiration-ms}") long t
  ) {
    users = u;
    passwords = p;
    key = k;
    ttl = t;
  }

  public Map<String, Object> register(
    String name,
    String email,
    String password,
    String slug
  ) {
    var c = users
      .findUniversity(slug)
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.NOT_FOUND,
          "University not found"
        )
      );
    String e = email.trim().toLowerCase(Locale.ROOT);
    if (
      !e.endsWith(
        "@" + c.get("email_domain").toString().toLowerCase(Locale.ROOT)
      )
    ) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Use university email"
    );
    if (
      users.findByEmail(c.get("id").toString(), e).isPresent()
    ) throw new ResponseStatusException(HttpStatus.CONFLICT, "Account exists");
    String id = UUID.randomUUID().toString();
    users.create(
      id,
      c.get("id").toString(),
      e,
      passwords.encode(password),
      name.trim()
    );
    return token(
      id,
      e,
      name,
      c.get("id").toString(),
      c.get("name").toString(),
      "STUDENT"
    );
  }

  public Map<String, Object> login(String email, String password, String slug) {
    var c = users
      .findUniversity(slug)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    var u = users
      .findByEmail(
        c.get("id").toString(),
        email.trim().toLowerCase(Locale.ROOT)
      )
      .orElseThrow(() ->
        new ResponseStatusException(
          HttpStatus.UNAUTHORIZED,
          "Invalid credentials"
        )
      );
    if (
      !passwords.matches(password, u.get("password_hash").toString())
    ) throw new ResponseStatusException(
      HttpStatus.UNAUTHORIZED,
      "Invalid credentials"
    );
    return token(
      u.get("id").toString(),
      email,
      u.get("full_name").toString(),
      c.get("id").toString(),
      c.get("name").toString(),
      u.get("role").toString()
    );
  }

  private Map<String, Object> token(
    String id,
    String email,
    String name,
    String uid,
    String uni,
    String role
  ) {
    String jwt = Jwts.builder()
      .subject(id)
      .claim("universityId", uid)
      .claim("role", role)
      .issuedAt(new Date())
      .expiration(new Date(System.currentTimeMillis() + ttl))
      .signWith(key)
      .compact();
    return Map.of(
      "token",
      jwt,
      "email",
      email,
      "fullName",
      name,
      "universityName",
      uni
    );
  }
}
