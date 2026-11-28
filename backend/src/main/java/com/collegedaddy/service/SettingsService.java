package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class SettingsService {

  private final JdbcTemplate db;

  public SettingsService(JdbcTemplate d) {
    db = d;
  }

  public Map<String, Object> get(CampusStudent u) {
    db.update(
      "insert into user_settings(user_id) values(?::uuid) on conflict do nothing",
      u.id()
    );
    return db.queryForMap(
      "select profile_visibility,message_privacy,email_notifications,push_notifications from user_settings where user_id=?::uuid",
      u.id()
    );
  }

  public Map<String, Object> update(CampusStudent u, Map<String, Object> p) {
    if (p.containsKey("profileVisibility")) {
      String v = p.get("profileVisibility").toString();
      if (
        !Set.of("CAMPUS", "PRIVATE").contains(v)
      ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
      db.update(
        "insert into user_settings(user_id,profile_visibility) values(?::uuid,?) on conflict(user_id) do update set profile_visibility=excluded.profile_visibility",
        u.id(),
        v
      );
    }
    if (p.containsKey("messagePrivacy")) {
      String v = p.get("messagePrivacy").toString();
      if (
        !Set.of("CAMPUS", "FOLLOWING", "NOBODY").contains(v)
      ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
      db.update(
        "insert into user_settings(user_id,message_privacy) values(?::uuid,?) on conflict(user_id) do update set message_privacy=excluded.message_privacy",
        u.id(),
        v
      );
    }
    if (p.containsKey("emailNotifications")) db.update(
      "insert into user_settings(user_id,email_notifications) values(?::uuid,?) on conflict(user_id) do update set email_notifications=excluded.email_notifications",
      u.id(),
      p.get("emailNotifications")
    );
    if (p.containsKey("pushNotifications")) db.update(
      "insert into user_settings(user_id,push_notifications) values(?::uuid,?) on conflict(user_id) do update set push_notifications=excluded.push_notifications",
      u.id(),
      p.get("pushNotifications")
    );
    return get(u);
  }
}
