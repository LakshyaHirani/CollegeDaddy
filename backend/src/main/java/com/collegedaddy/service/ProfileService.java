package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import com.collegedaddy.repository.UserRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ProfileService {

  private final UserRepository users;
  private final JdbcTemplate db;

  public ProfileService(UserRepository u, JdbcTemplate d) {
    users = u;
    db = d;
  }

  public Map<String, Object> get(String id, CampusStudent viewer) {
    var p = users
      .findProfile(id)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    if (
      viewer != null &&
      !viewer.universityId().equals(p.get("university_id").toString())
    ) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    var v = db.queryForList(
      "select profile_visibility from user_settings where user_id=?::uuid",
      id
    );
    if (
      !id.equals(viewer == null ? null : viewer.id()) &&
      !v.isEmpty() &&
      "PRIVATE".equals(v.get(0).get("profile_visibility"))
    ) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    p.put(
      "followers",
      db.queryForObject(
        "select count(*) from user_follows where followee_id=?::uuid",
        Long.class,
        id
      )
    );
    p.put(
      "following",
      db.queryForObject(
        "select count(*) from user_follows where follower_id=?::uuid",
        Long.class,
        id
      )
    );
    p.put(
      "posts",
      db.queryForList(
        "select id,content,created_at,like_count,comment_count from community_posts where student_id=?::uuid order by created_at desc limit 30",
        id
      )
    );
    return p;
  }

  public Map<String, Object> update(
    CampusStudent u,
    String n,
    String h,
    String b,
    String a
  ) {
    users.updateProfile(
      u.id(),
      n,
      h == null ? "" : h,
      b == null ? "" : b,
      a == null ? "" : a
    );
    return get(u.id(), u);
  }
}
