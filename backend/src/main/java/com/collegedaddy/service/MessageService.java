package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import com.collegedaddy.repository.MessageRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MessageService {

  private final MessageRepository repo;
  private final JdbcTemplate db;

  public MessageService(MessageRepository r, JdbcTemplate d) {
    repo = r;
    db = d;
  }

  public List<Map<String, Object>> conversations(CampusStudent u) {
    return repo.conversations(u.id());
  }

  public List<Map<String, Object>> messages(CampusStudent u, String id) {
    return repo.messages(id, u.id());
  }

  public String start(CampusStudent u, String recipient) {
    var r = db.queryForList(
      "select university_id from students where id=?::uuid and account_status='ACTIVE'",
      recipient
    );
    if (
      r.isEmpty() ||
      !u.universityId().equals(r.get(0).get("university_id").toString())
    ) throw new ResponseStatusException(HttpStatus.NOT_FOUND);
    var p = db.queryForList(
      "select message_privacy from user_settings where user_id=?::uuid",
      recipient
    );
    if (!p.isEmpty()) {
      String v = p.get(0).get("message_privacy").toString();
      if (
        v.equals("NOBODY") ||
        (v.equals("FOLLOWING") &&
          !Boolean.TRUE.equals(
            db.queryForObject(
              "select exists(select 1 from user_follows where follower_id=?::uuid and followee_id=?::uuid)",
              Boolean.class,
              recipient,
              u.id()
            )
          ))
      ) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    return repo.start(u.id(), recipient);
  }

  public Map<String, Object> send(CampusStudent u, String id, String body) {
    return repo.send(id, u.id(), u.fullName(), body);
  }
}
