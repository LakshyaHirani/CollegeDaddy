package com.collegedaddy.controller;

import com.collegedaddy.service.SocialService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class SocialController {

  private final SocialService social;

  public SocialController(SocialService s) {
    social = s;
  }

  public record CommentBody(@NotBlank @Size(max = 2000) String body) {}

  @PostMapping("/posts/{id}/like")
  public ResponseEntity<Void> like(@PathVariable String id, Authentication a) {
    social.like(CurrentUser.from(a), id);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/posts/{id}/like")
  public ResponseEntity<Void> unlike(
    @PathVariable String id,
    Authentication a
  ) {
    social.unlike(CurrentUser.from(a), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/posts/{id}/comments")
  public List<Map<String, Object>> comments(
    @PathVariable String id,
    Authentication a
  ) {
    return social.comments(CurrentUser.from(a), id);
  }

  @PostMapping("/posts/{id}/comments")
  public Map<String, Object> comment(
    @PathVariable String id,
    @Valid @RequestBody CommentBody r,
    Authentication a
  ) {
    return social.comment(CurrentUser.from(a), id, r.body());
  }

  @PostMapping("/users/{id}/follow")
  public ResponseEntity<Void> follow(
    @PathVariable String id,
    Authentication a
  ) {
    social.follow(CurrentUser.from(a), id);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/users/{id}/follow")
  public ResponseEntity<Void> unfollow(
    @PathVariable String id,
    Authentication a
  ) {
    social.unfollow(CurrentUser.from(a), id);
    return ResponseEntity.noContent().build();
  }
}
