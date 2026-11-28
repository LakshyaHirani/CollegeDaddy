package com.collegedaddy.repository;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcSocialRepository implements SocialRepository {

  private final JdbcTemplate db;

  public JdbcSocialRepository(JdbcTemplate d) {
    db = d;
  }

  public boolean like(String p, String u, String c) {
    int n = db.update(
      "insert into post_likes(post_id,user_id) select id,?::uuid from community_posts where id=?::uuid and university_id=?::uuid on conflict do nothing",
      u,
      p,
      c
    );
    if (n > 0) db.update(
      "update community_posts set like_count=like_count+1 where id=?::uuid",
      p
    );
    return n > 0;
  }

  public boolean unlike(String p, String u) {
    int n = db.update(
      "delete from post_likes where post_id=?::uuid and user_id=?::uuid",
      p,
      u
    );
    if (n > 0) db.update(
      "update community_posts set like_count=greatest(0,like_count-1) where id=?::uuid",
      p
    );
    return n > 0;
  }

  public List<Map<String, Object>> comments(String p, String c) {
    return db.queryForList(
      "select c.id,c.body,c.created_at,u.id user_id,u.full_name,u.avatar_url from post_comments c join students u on u.id=c.user_id join community_posts p on p.id=c.post_id where c.post_id=?::uuid and p.university_id=?::uuid and c.deleted_at is null order by c.created_at limit 100",
      p,
      c
    );
  }

  public Map<String, Object> addComment(
    String p,
    String u,
    String c,
    String body
  ) {
    String id = UUID.randomUUID().toString();
    int n = db.update(
      "insert into post_comments(id,post_id,user_id,body) select ?::uuid,id,?::uuid,? from community_posts where id=?::uuid and university_id=?::uuid",
      id,
      u,
      body,
      p,
      c
    );
    if (
      n == 0
    ) throw new org.springframework.web.server.ResponseStatusException(
      org.springframework.http.HttpStatus.NOT_FOUND
    );
    db.update(
      "update community_posts set comment_count=comment_count+1 where id=?::uuid",
      p
    );
    return db.queryForMap(
      "select c.id,c.body,c.created_at,u.full_name from post_comments c join students u on u.id=c.user_id where c.id=?::uuid",
      id
    );
  }

  public void follow(String a, String b) {
    db.update(
      "insert into user_follows(follower_id,followee_id) values(?::uuid,?::uuid) on conflict do nothing",
      a,
      b
    );
  }

  public void unfollow(String a, String b) {
    db.update(
      "delete from user_follows where follower_id=?::uuid and followee_id=?::uuid",
      a,
      b
    );
  }
}
