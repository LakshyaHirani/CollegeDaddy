package com.collegedaddy.domain;

public record CampusStudent(
  String id,
  String universityId,
  String email,
  String fullName,
  String role
) {
  public boolean isAdmin() {
    return "ADMIN".equals(role);
  }
}
