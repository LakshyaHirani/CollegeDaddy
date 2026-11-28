package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import com.collegedaddy.repository.AdminRepository;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {

  private final AdminRepository repo;

  public AdminService(AdminRepository r) {
    repo = r;
  }

  private void check(CampusStudent u) {
    if (!u.isAdmin()) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Admin role required"
    );
  }

  public List<Map<String, Object>> users(CampusStudent u) {
    check(u);
    return repo.users();
  }

  public void status(CampusStudent u, String id, String action, String reason) {
    check(u);
    if (
      !Set.of("SUSPEND", "REACTIVATE").contains(action)
    ) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
    repo.changeStatus(
      u.id(),
      id,
      action.equals("SUSPEND") ? "SUSPENDED" : "ACTIVE",
      reason
    );
  }

  public void remove(CampusStudent u, String id, String reason) {
    check(u);
    repo.removePost(u.id(), id, reason);
  }
}
