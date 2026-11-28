package com.collegedaddy.repository;

import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class JdbcMessageRepository implements MessageRepository {

  private final JdbcTemplate db;

  public JdbcMessageRepository(JdbcTemplate d) {
    db = d;
  }

  private void member(String c, String u) {
    if (
      db.queryForObject(
        "select count(*) from conversation_members where conversation_id=?::uuid and user_id=?::uuid",
        Integer.class,
        c,
        u
      ) == 0
    ) throw new org.springframework.web.server.ResponseStatusException(
      org.springframework.http.HttpStatus.NOT_FOUND
    );
  }

  public List<Map<String, Object>> conversations(String u) {
    return db.queryForList(
      "select c.id,c.last_message_at,(select s.full_name from conversation_members m join students s on s.id=m.user_id where m.conversation_id=c.id and m.user_id<>?::uuid limit 1) other_user,(select d.body from direct_messages d where d.conversation_id=c.id order by d.created_at desc limit 1) last_message from conversations c join conversation_members m on m.conversation_id=c.id where m.user_id=?::uuid order by c.last_message_at desc",
      u,
      u
    );
  }

  public List<Map<String, Object>> messages(String c, String u) {
    member(c, u);
    db.update(
      "update conversation_members set last_read_at=now() where conversation_id=?::uuid and user_id=?::uuid",
      c,
      u
    );
    return db.queryForList(
      "select d.id,d.body,d.created_at,d.sender_id,s.full_name sender_name from direct_messages d join students s on s.id=d.sender_id where d.conversation_id=?::uuid and d.deleted_at is null order by d.created_at limit 200",
      c
    );
  }

  public String start(String u, String v) {
    var rows = db.queryForList(
      "select c.id from conversations c join conversation_members a on a.conversation_id=c.id and a.user_id=?::uuid join conversation_members b on b.conversation_id=c.id and b.user_id=?::uuid where (select count(*) from conversation_members x where x.conversation_id=c.id)=2",
      u,
      v
    );
    if (!rows.isEmpty()) return rows.get(0).get("id").toString();
    String id = UUID.randomUUID().toString();
    db.update("insert into conversations(id) values(?::uuid)", id);
    db.update(
      "insert into conversation_members(conversation_id,user_id) values(?::uuid,?::uuid),(?::uuid,?::uuid)",
      id,
      u,
      id,
      v
    );
    return id;
  }

  public Map<String, Object> send(
    String c,
    String u,
    String name,
    String body
  ) {
    member(c, u);
    String id = UUID.randomUUID().toString();
    db.update(
      "insert into direct_messages(id,conversation_id,sender_id,body) values(?::uuid,?::uuid,?::uuid,?)",
      id,
      c,
      u,
      body
    );
    db.update(
      "update conversations set last_message_at=now() where id=?::uuid",
      c
    );
    return Map.of("id", id, "body", body, "sender_id", u, "sender_name", name);
  }
}
