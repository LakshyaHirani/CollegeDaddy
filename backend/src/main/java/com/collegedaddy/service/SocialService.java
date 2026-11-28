package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import com.collegedaddy.repository.SocialRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SocialService {

  private final SocialRepository repo;
  private final JdbcTemplate db;

  public SocialService(SocialRepository r, JdbcTemplate d) {
    repo = r;
    db = d;
  }

  public void like(CampusStudent u, String p) {
    if (
      !repo.like(p, u.id(), u.universityId()) &&
      !Boolean.TRUE.equals(
        db.queryForObject(
          "select exists(select 1 from community_posts where id=?::uuid and university_id=?::uuid)",
          Boolean.class,
          p,
          u.universityId()
        )
      )
    ) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
  }

  public void unlike(CampusStudent u, String p) {
    repo.unlike(p, u.id());
  }

  public List<Map<String, Object>> comments(CampusStudent u, String p) {
    return repo.comments(p, u.universityId());
  }

  public Map<String, Object> comment(CampusStudent u, String p, String b) {
    return repo.addComment(p, u.id(), u.universityId(), b);
  }

  public void follow(CampusStudent u, String id) {
    if (u.id().equals(id)) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST
    );
    var r = db.queryForList(
      "select university_id from students where id=?::uuid and account_status='ACTIVE'",
      id
    );
    if (
      r.isEmpty() ||
      !u.universityId().equals(r.get(0).get("university_id").toString())
    ) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    repo.follow(u.id(), id);
  }

  public void unfollow(CampusStudent u, String id) {
    repo.unfollow(u.id(), id);
  }
}
