package com.collegedaddy.security;

import com.collegedaddy.domain.CampusStudent;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.List;
import javax.crypto.SecretKey;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JdbcTemplate db;
  private final SecretKey key;

  public JwtAuthenticationFilter(JdbcTemplate d, SecretKey k) {
    db = d;
    key = k;
  }

  protected void doFilterInternal(
    HttpServletRequest q,
    HttpServletResponse p,
    FilterChain c
  ) throws ServletException, IOException {
    String h = q.getHeader("Authorization");
    if (h != null && h.startsWith("Bearer ")) try {
      var cl = Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(h.substring(7))
        .getPayload();
      var rows = db.query(
        "select id,university_id,email,full_name,role from students where id=?::uuid and account_status='ACTIVE'",
        (r, n) ->
          new CampusStudent(
            r.getString(1),
            r.getString(2),
            r.getString(3),
            r.getString(4),
            r.getString(5)
          ),
        cl.getSubject()
      );
      if (!rows.isEmpty()) {
        var u = rows.get(0);
        SecurityContextHolder.getContext().setAuthentication(
          new UsernamePasswordAuthenticationToken(
            u,
            null,
            List.of(new SimpleGrantedAuthority("ROLE_" + u.role()))
          )
        );
      }
    } catch (RuntimeException ex) {
      SecurityContextHolder.clearContext();
    }
    c.doFilter(q, p);
  }
}
