package com.collegedaddy.repository;

import java.util.*;

public interface MessageRepository {
  List<Map<String, Object>> conversations(String user);
  List<Map<String, Object>> messages(String conversation, String user);
  String start(String user, String recipient);
  Map<String, Object> send(
    String conversation,
    String user,
    String name,
    String body
  );
}
