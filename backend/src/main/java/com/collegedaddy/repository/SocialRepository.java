package com.collegedaddy.repository;

import java.util.*;

public interface SocialRepository {
  boolean like(String post, String user, String campus);
  boolean unlike(String post, String user);
  List<Map<String, Object>> comments(String post, String campus);
  Map<String, Object> addComment(
    String post,
    String user,
    String campus,
    String body
  );
  void follow(String follower, String followee);
  void unfollow(String follower, String followee);
}
