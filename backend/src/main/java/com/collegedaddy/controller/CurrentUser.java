package com.collegedaddy.controller;

import com.collegedaddy.domain.CampusStudent;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

final class CurrentUser {

  private CurrentUser() {}

  static CampusStudent from(Authentication a) {
    if (
      a == null || !(a.getPrincipal() instanceof CampusStudent u)
    ) throw new ResponseStatusException(
      HttpStatus.UNAUTHORIZED,
      "Sign in required"
    );
    return u;
  }
}
