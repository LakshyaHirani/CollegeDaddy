package com.collegedaddy.controller;

import com.collegedaddy.service.FeedService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1")
public class FeedController {

  private final FeedService feed;

  public FeedController(FeedService f) {
    feed = f;
  }

  public record CreatePost(@NotBlank @Size(max = 3000) String content) {}

  @GetMapping("/feed")
  public List<Map<String, Object>> feed(
    @RequestParam(required = false) String before,
    @RequestParam(defaultValue = "20") int size,
    Authentication a
  ) {
    return feed.page(CurrentUser.from(a), before, size);
  }

  @PostMapping("/posts")
  public Map<String, Object> post(
    @Valid @RequestBody CreatePost r,
    Authentication a
  ) {
    return feed.publish(CurrentUser.from(a), r.content().trim());
  }
}
