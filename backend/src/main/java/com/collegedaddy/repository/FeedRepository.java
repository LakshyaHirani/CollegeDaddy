package com.collegedaddy.repository;

import java.util.*;

public interface FeedRepository {
  int followerCount(String author);
  void createPost(
    String id,
    String campus,
    String author,
    String content,
    String mode
  );
  void fanout(String post, String author);
  List<Map<String, Object>> fetchFeed(String user, String before, int limit);
}
