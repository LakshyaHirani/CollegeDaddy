package com.collegedaddy.controller;

import com.collegedaddy.service.ProfileService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class ProfileController {

  private final ProfileService profiles;

  public ProfileController(ProfileService p) {
    profiles = p;
  }

  public record ProfileUpdate(
    @NotBlank @Size(max = 120) String fullName,
    @Size(max = 140) String headline,
    @Size(max = 500) String bio,
    @Size(max = 600) String avatarUrl
  ) {}

  @GetMapping("/me")
  public Map<String, Object> me(Authentication a) {
    var u = CurrentUser.from(a);
    return profiles.get(u.id(), u);
  }

  @PatchMapping("/me")
  public Map<String, Object> update(
    @Valid @RequestBody ProfileUpdate r,
    Authentication a
  ) {
    return profiles.update(
      CurrentUser.from(a),
      r.fullName(),
      r.headline(),
      r.bio(),
      r.avatarUrl()
    );
  }

  @GetMapping("/profiles/{id}")
  public Map<String, Object> profile(
    @PathVariable String id,
    Authentication a
  ) {
    return profiles.get(id, CurrentUser.from(a));
  }
}
