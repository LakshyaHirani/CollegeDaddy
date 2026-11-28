package com.collegedaddy.repository;

import java.util.*;

public interface AdminRepository {
  List<Map<String, Object>> users();
  void changeStatus(String admin, String user, String status, String reason);
  void removePost(String admin, String post, String reason);
}
