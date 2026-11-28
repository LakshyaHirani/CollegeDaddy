package com.collegedaddy.controller;

import com.collegedaddy.service.SettingsService;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

  private final SettingsService settings;

  public SettingsController(SettingsService s) {
    settings = s;
  }

  @GetMapping
  public Map<String, Object> get(Authentication a) {
    return settings.get(CurrentUser.from(a));
  }

  @PatchMapping
  public Map<String, Object> update(
    @RequestBody Map<String, Object> p,
    Authentication a
  ) {
    return settings.update(CurrentUser.from(a), p);
  }
}
