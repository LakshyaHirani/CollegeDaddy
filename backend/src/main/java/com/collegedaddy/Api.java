package com.collegedaddy;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.*;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.SecretKey;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Configuration
class AppSecurity {
 @Bean SecretKey signingKey(@Value("${app.jwt.secret}")String secret){return Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));}
 @Bean PasswordEncoder passwordEncoder(){return new BCryptPasswordEncoder(12);}
 @Bean CorsConfigurationSource corsConfigurationSource(){CorsConfiguration c=new CorsConfiguration();c.setAllowedOrigins(List.of("http://localhost:5173"));c.setAllowedMethods(List.of("GET","POST","PATCH","PUT","DELETE","OPTIONS"));c.setAllowedHeaders(List.of("Authorization","Content-Type"));c.setAllowCredentials(true);UrlBasedCorsConfigurationSource s=new UrlBasedCorsConfigurationSource();s.registerCorsConfiguration("/**",c);return s;}
 @Bean SecurityFilterChain security(HttpSecurity http,JdbcTemplate db,SecretKey key)throws Exception{
  OncePerRequestFilter jwt=new OncePerRequestFilter(){
   protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
    String h=req.getHeader("Authorization");
    if(h!=null&&h.startsWith("Bearer "))try{
     var claims=Jwts.parser().verifyWith(key).build().parseSignedClaims(h.substring(7)).getPayload();
     var rows=db.queryForList("select id,university_id,email,full_name,role from students where id=?::uuid and account_status='ACTIVE'",claims.getSubject());
     if(!rows.isEmpty()){var row=rows.get(0);var principal=new CampusStudent(row.get("id").toString(),row.get("university_id").toString(),row.get("email").toString(),row.get("full_name").toString(),row.get("role").toString());var auth=new UsernamePasswordAuthenticationToken(principal,null,List.of(new SimpleGrantedAuthority("ROLE_"+principal.role())));org.springframework.security.core.context.SecurityContextHolder.getContext().setAuthentication(auth);}
    }catch(RuntimeException ignored){}
    chain.doFilter(req,res);
   }
  };
  return http.cors(c->c.configurationSource(corsConfigurationSource())).csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/v1/auth/**","/actuator/health").permitAll().requestMatchers(HttpMethod.GET,"/api/v1/**").permitAll().anyRequest().authenticated())
   .addFilterBefore(jwt,UsernamePasswordAuthenticationFilter.class).build();
 }
}
record CampusStudent(String id,String universityId,String email,String fullName,String role){}
@RestController
@RequestMapping("/api/v1")
class CampusApi {
 private final JdbcTemplate db; private final PasswordEncoder passwords; private final SecretKey key; private final long expiry;
 CampusApi(JdbcTemplate db,PasswordEncoder passwords,SecretKey key,@Value("${app.jwt.expiration-ms}")long expiry){this.db=db;this.passwords=passwords;this.key=key;this.expiry=expiry;}
 record Register(@NotBlank String fullName,@Email @NotBlank String email,@Size(min=10,max=72)String password,@NotBlank String universitySlug){}
 record Login(@Email @NotBlank String email,@NotBlank String password,@NotBlank String universitySlug){}
 record AuthResult(String token,String fullName,String email,String universityName){}
 record NewListing(@NotBlank @Size(max=140)String title,@NotBlank @Size(max=3000)String description,@NotNull @DecimalMin("0.01")BigDecimal price,@NotBlank String category){}
 record NewPost(@NotBlank @Size(max=3000)String content){}
 private Map<String,Object> campus(String slug){var rows=db.queryForList("select id,name,email_domain from universities where slug=? and active=true",slug);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"University not found");return rows.get(0);}
 private CampusStudent student(org.springframework.security.core.Authentication a){if(a==null||!(a.getPrincipal() instanceof CampusStudent s))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required");return s;}
 private AuthResult authResult(String id,String email,String name,String universityId,String universityName,String role){String token=Jwts.builder().subject(id).claim("universityId",universityId).claim("role",role).issuedAt(new Date()).expiration(new Date(System.currentTimeMillis()+expiry)).signWith(key).compact();return new AuthResult(token,name,email,universityName);}
 @PostMapping("/auth/register") ResponseEntity<AuthResult> register(@Valid @RequestBody Register r){var u=campus(r.universitySlug());String email=r.email().trim().toLowerCase(Locale.ROOT);String domain=u.get("email_domain").toString().toLowerCase(Locale.ROOT);if(!email.endsWith("@"+domain))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Use your university email address");if(!db.queryForList("select id from students where university_id=? and email=?",u.get("id"),email).isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Account already exists");String id=UUID.randomUUID().toString();db.update("insert into students(id,university_id,email,password_hash,full_name) values(?::uuid,?::uuid,?,?,?)",id,u.get("id"),email,passwords.encode(r.password()),r.fullName().trim());return ResponseEntity.status(201).body(authResult(id,email,r.fullName(),u.get("id").toString(),u.get("name").toString(),"STUDENT"));}
 @PostMapping("/auth/login") AuthResult login(@Valid @RequestBody Login r){var u=campus(r.universitySlug());var rows=db.queryForList("select id,email,password_hash,full_name,role from students where university_id=? and email=?",u.get("id"),r.email().trim().toLowerCase(Locale.ROOT));if(rows.isEmpty()||!passwords.matches(r.password(),rows.get(0).get("password_hash").toString()))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid credentials");var x=rows.get(0);return authResult(x.get("id").toString(),x.get("email").toString(),x.get("full_name").toString(),u.get("id").toString(),u.get("name").toString(),x.get("role").toString());}
 @GetMapping("/universities") List<Map<String,Object>> universities(){return db.queryForList("select slug,name from universities where active=true order by name");}
 @GetMapping("/listings") List<Map<String,Object>> listings(@RequestParam String university,@RequestParam(defaultValue="0")int page,@RequestParam(defaultValue="24")int size,@RequestParam(required=false)String category){var u=campus(university);int limit=Math.min(50,Math.max(1,size)),offset=Math.max(0,page)*limit;if(category==null||category.isBlank())return db.queryForList("select l.id,l.title,l.description,l.price,l.category,s.full_name as seller_name,l.created_at from listings l join students s on s.id=l.student_id where l.university_id=? and l.status='ACTIVE' order by l.created_at desc limit ? offset ?",u.get("id"),limit,offset);return db.queryForList("select l.id,l.title,l.description,l.price,l.category,s.full_name as seller_name,l.created_at from listings l join students s on s.id=l.student_id where l.university_id=? and l.status='ACTIVE' and lower(l.category)=lower(?) order by l.created_at desc limit ? offset ?",u.get("id"),category,limit,offset);}
 @PostMapping("/listings") ResponseEntity<Map<String,Object>> createListing(@Valid @RequestBody NewListing r,org.springframework.security.core.Authentication a){var s=student(a);String id=UUID.randomUUID().toString();db.update("insert into listings(id,university_id,student_id,title,description,price,category) values(?::uuid,?::uuid,?::uuid,?,?,?,?)",id,s.universityId(),s.id(),r.title(),r.description(),r.price(),r.category());return ResponseEntity.status(201).body(Map.of("id",id,"title",r.title(),"description",r.description(),"price",r.price(),"category",r.category(),"sellerName",s.fullName()));}
 @GetMapping("/community/posts") List<Map<String,Object>> feed(@RequestParam String university,@RequestParam(defaultValue="0")int page){var u=campus(university);return db.queryForList("select p.id,p.content,s.full_name as author_name,p.created_at from community_posts p join students s on s.id=p.student_id where p.university_id=? order by p.created_at desc limit 30 offset ?",u.get("id"),Math.max(0,page)*30);}
 @PostMapping("/community/posts") ResponseEntity<Map<String,Object>> post(@Valid @RequestBody NewPost r,org.springframework.security.core.Authentication a){var s=student(a);String id=UUID.randomUUID().toString();db.update("insert into community_posts(id,university_id,student_id,content) values(?::uuid,?::uuid,?::uuid,?)",id,s.universityId(),s.id(),r.content());return ResponseEntity.status(201).body(Map.of("id",id,"content",r.content(),"authorName",s.fullName()));}
 @GetMapping("/announcements") List<Map<String,Object>> announcements(@RequestParam String university){var u=campus(university);return db.queryForList("select id,title,body,pinned,created_at from announcements where university_id=? order by pinned desc,created_at desc limit 30",u.get("id"));}
}
