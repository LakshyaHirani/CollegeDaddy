package com.collegedaddy.controller;

import com.collegedaddy.service.AdminService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

  private final AdminService admin;

  public AdminController(AdminService a) {
    admin = a;
  }

  public record Moderation(
    @NotBlank String action,
    @Size(max = 500) String reason
  ) {}

  @GetMapping("/users")
  public List<Map<String, Object>> users(Authentication a) {
    return admin.users(CurrentUser.from(a));
  }

  @PostMapping("/users/{id}/suspend")
  public ResponseEntity<Void> status(
    @PathVariable String id,
    @Valid @RequestBody Moderation r,
    Authentication a
  ) {
    admin.status(CurrentUser.from(a), id, r.action(), r.reason());
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{id}")
  public ResponseEntity<Void> remove(
    @PathVariable String id,
    @Valid @RequestBody Moderation r,
    Authentication a
  ) {
    admin.remove(CurrentUser.from(a), id, r.reason());
    return ResponseEntity.noContent().build();
  }
}
