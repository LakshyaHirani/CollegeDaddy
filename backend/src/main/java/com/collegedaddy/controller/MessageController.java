package com.collegedaddy.controller;

import com.collegedaddy.service.MessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/conversations")
public class MessageController {

  private final MessageService messages;

  public MessageController(MessageService m) {
    messages = m;
  }

  public record Start(@NotBlank String recipientId) {}

  public record Send(@NotBlank @Size(max = 4000) String body) {}

  @GetMapping
  public List<Map<String, Object>> list(Authentication a) {
    return messages.conversations(CurrentUser.from(a));
  }

  @PostMapping
  public ResponseEntity<?> start(
    @Valid @RequestBody Start r,
    Authentication a
  ) {
    return ResponseEntity.ok(
      Map.of(
        "conversationId",
        messages.start(CurrentUser.from(a), r.recipientId())
      )
    );
  }

  @GetMapping("/{id}/messages")
  public List<Map<String, Object>> messages(
    @PathVariable String id,
    Authentication a
  ) {
    return messages.messages(CurrentUser.from(a), id);
  }

  @PostMapping("/{id}/messages")
  public ResponseEntity<?> send(
    @PathVariable String id,
    @Valid @RequestBody Send r,
    Authentication a
  ) {
    return ResponseEntity.status(201).body(
      messages.send(CurrentUser.from(a), id, r.body())
    );
  }
}
