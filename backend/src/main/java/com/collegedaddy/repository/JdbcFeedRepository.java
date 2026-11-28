package com.collegedaddy.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcFeedRepository implements FeedRepository {

  private final JdbcTemplate db;

  public JdbcFeedRepository(JdbcTemplate d) {
    db = d;
  }

  public int followerCount(String a) {
    return db.queryForObject(
      "select count(*) from user_follows where followee_id=?::uuid",
      Integer.class,
      a
    );
  }

  public void createPost(
    String id,
    String c,
    String a,
    String body,
    String mode
  ) {
    db.update(
      "insert into community_posts(id,university_id,student_id,content,fanout_mode) values(?::uuid,?::uuid,?::uuid,?,?)",
      id,
      c,
      a,
      body,
      mode
    );
  }

  public void fanout(String p, String a) {
    db.update(
      "insert into feed_inbox(user_id,post_id,author_id,created_at) select follower_id,?::uuid,?::uuid,now() from user_follows where followee_id=?::uuid on conflict do nothing",
      p,
      a,
      a
    );
  }

  public List<Map<String, Object>> fetchFeed(
    String u,
    String before,
    int limit
  ) {
    Timestamp t =
      before == null || before.isBlank()
        ? null
        : Timestamp.from(Instant.parse(before));
    String q = """
    WITH candidates AS (SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id author_id FROM feed_inbox i JOIN community_posts p ON p.id=i.post_id WHERE i.user_id=?::uuid AND (?::timestamptz IS NULL OR i.created_at<?::timestamptz) UNION SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id FROM community_posts p JOIN user_follows f ON f.followee_id=p.student_id WHERE f.follower_id=?::uuid AND p.fanout_mode='PULL' AND (?::timestamptz IS NULL OR p.created_at<?::timestamptz) UNION SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id FROM community_posts p WHERE p.student_id=?::uuid AND (?::timestamptz IS NULL OR p.created_at<?::timestamptz)) SELECT c.*,s.full_name author_name,s.headline,s.avatar_url,exists(select 1 from post_likes l where l.post_id=c.id and l.user_id=?::uuid) liked FROM candidates c JOIN students s ON s.id=c.author_id ORDER BY c.created_at DESC,c.id DESC LIMIT ?
    """;
    return db.queryForList(q, u, t, t, u, t, t, u, t, t, u, limit);
  }
}
