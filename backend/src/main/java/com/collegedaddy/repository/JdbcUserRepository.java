package com.collegedaddy.repository;

import com.collegedaddy.domain.CampusStudent;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcUserRepository implements UserRepository {

  private final JdbcTemplate db;

  public JdbcUserRepository(JdbcTemplate d) {
    db = d;
  }

  public Optional<Map<String, Object>> findUniversity(String s) {
    return db
      .queryForList(
        "select id,name,email_domain from universities where slug=? and active=true",
        s
      )
      .stream()
      .findFirst();
  }

  public Optional<Map<String, Object>> findByEmail(String c, String e) {
    return db
      .queryForList(
        "select id,email,password_hash,full_name,role from students where university_id=?::uuid and email=?",
        c,
        e
      )
      .stream()
      .findFirst();
  }

  public Optional<CampusStudent> findActiveById(String id) {
    return db
      .query(
        "select id,university_id,email,full_name,role from students where id=?::uuid and account_status='ACTIVE'",
        (r, n) ->
          new CampusStudent(
            r.getString(1),
            r.getString(2),
            r.getString(3),
            r.getString(4),
            r.getString(5)
          ),
        id
      )
      .stream()
      .findFirst();
  }

  public Optional<Map<String, Object>> findProfile(String id) {
    return db
      .queryForList(
        "select s.id,s.email,s.full_name,s.role,s.university_id,u.name university_name,s.headline,s.bio,s.avatar_url from students s join universities u on u.id=s.university_id where s.id=?::uuid and s.account_status='ACTIVE'",
        id
      )
      .stream()
      .findFirst();
  }

  public void create(String id, String c, String e, String h, String n) {
    db.update(
      "insert into students(id,university_id,email,password_hash,full_name) values(?::uuid,?::uuid,?,?,?)",
      id,
      c,
      e,
      h,
      n
    );
  }

  public void updateProfile(String id, String n, String h, String b, String a) {
    db.update(
      "update students set full_name=?,headline=?,bio=?,avatar_url=?,updated_at=now() where id=?::uuid",
      n,
      h,
      b,
      a,
      id
    );
  }
}
