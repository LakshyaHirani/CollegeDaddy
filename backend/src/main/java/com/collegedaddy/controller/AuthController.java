package com.collegedaddy.controller;

import com.collegedaddy.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

  private final AuthService auth;

  public AuthController(AuthService a) {
    auth = a;
  }

  public record Signup(
    @NotBlank String fullName,
    @Email @NotBlank String email,
    @Size(min = 10, max = 72) String password,
    @NotBlank String universitySlug
  ) {}

  public record Login(
    @Email @NotBlank String email,
    @NotBlank String password,
    @NotBlank String universitySlug
  ) {}

  @PostMapping("/register")
  public Map<String, Object> register(@Valid @RequestBody Signup r) {
    return auth.register(
      r.fullName(),
      r.email(),
      r.password(),
      r.universitySlug()
    );
  }

  @PostMapping("/login")
  public Map<String, Object> login(@Valid @RequestBody Login r) {
    return auth.login(r.email(), r.password(), r.universitySlug());
  }
}
