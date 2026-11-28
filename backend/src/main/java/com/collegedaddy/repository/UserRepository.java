package com.collegedaddy.repository;

import com.collegedaddy.domain.CampusStudent;
import java.util.*;

public interface UserRepository {
  Optional<Map<String, Object>> findUniversity(String slug);
  Optional<Map<String, Object>> findByEmail(String campus, String email);
  Optional<CampusStudent> findActiveById(String id);
  Optional<Map<String, Object>> findProfile(String id);
  void create(String id, String campus, String email, String hash, String name);
  void updateProfile(
    String id,
    String name,
    String headline,
    String bio,
    String avatar
  );
}
