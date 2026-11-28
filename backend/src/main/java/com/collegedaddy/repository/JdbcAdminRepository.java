package com.collegedaddy.repository;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcAdminRepository implements AdminRepository {

  private final JdbcTemplate db;

  public JdbcAdminRepository(JdbcTemplate d) {
    db = d;
  }

  public List<Map<String, Object>> users() {
    return db.queryForList(
      "select id,email,full_name,role,account_status,created_at from students order by created_at desc limit 200"
    );
  }

  public void changeStatus(String a, String u, String s, String r) {
    db.update("update students set account_status=? where id=?::uuid", s, u);
    db.update(
      "insert into moderation_actions(admin_id,target_user_id,action,reason) values(?::uuid,?::uuid,?,?)",
      a,
      u,
      s,
      r
    );
  }

  public void removePost(String a, String p, String r) {
    db.update(
      "insert into moderation_actions(admin_id,post_id,action,reason) values(?::uuid,?::uuid,'REMOVE_POST',?)",
      a,
      p,
      r
    );
    db.update("delete from community_posts where id=?::uuid", p);
  }
}
