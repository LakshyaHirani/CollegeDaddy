package com.collegedaddy;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;

/**
 * Social graph, hybrid feed, profiles, reactions, comments, DMs and admin moderation.
 * Authenticated principal is populated by AppSecurity's JWT filter.
 */
record ProfilePatch(@NotBlank @Size(max=120) String fullName,@Size(max=140) String headline,@Size(max=500) String bio,@Size(max=600) String avatarUrl){}
record PostRequest(@NotBlank @Size(max=3000) String content){}
record CommentRequest(@NotBlank @Size(max=2000) String body){}
record MessageRequest(@NotBlank @Size(max=4000) String body){}
record StartConversation(@NotBlank String recipientId){}
record SettingsPatch(String profileVisibility,String messagePrivacy,Boolean emailNotifications,Boolean pushNotifications){}
record AdminAction(@NotBlank String action,@Size(max=500) String reason){}
record Me(String id,String email,String fullName,String role,String universityId,String universityName,String headline,String bio,String avatarUrl){}
@Service
class FeedService {
 private final JdbcTemplate db;
 static final int PUSH_FOLLOWER_LIMIT=5000;
 FeedService(JdbcTemplate db){this.db=db;}
 @Transactional
 Map<String,Object> publish(CampusStudent author,String content){
  String id=UUID.randomUUID().toString();
  int followers=db.queryForObject("select count(*) from user_follows where followee_id=?::uuid",Integer.class,author.id());
  String mode=followers>PUSH_FOLLOWER_LIMIT?"PULL":"PUSH";
  db.update("insert into community_posts(id,university_id,student_id,content,fanout_mode) values(?::uuid,?::uuid,?::uuid,?,?)",id,author.universityId(),author.id(),content,mode);
  if(mode.equals("PUSH")){
   db.update("insert into feed_inbox(user_id,post_id,author_id,created_at) select follower_id,?::uuid,?::uuid,now() from user_follows where followee_id=?::uuid",id,author.id(),author.id());
  }
  return db.queryForMap("select p.id,p.content,p.created_at,p.like_count,p.comment_count,s.id as author_id,s.full_name as author_name,s.headline,s.avatar_url from community_posts p join students s on s.id=p.student_id where p.id=?::uuid",id);
 }
 List<Map<String,Object>> page(CampusStudent user,String before,int size){
  int limit=Math.min(50,Math.max(1,size));
  Timestamp cursor=null;
  if(before!=null&&!before.isBlank())try{cursor=Timestamp.from(Instant.parse(before));}catch(Exception e){throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Invalid cursor");}
  String sql="""
   WITH candidates AS (
    SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id AS author_id
    FROM feed_inbox fi JOIN community_posts p ON p.id=fi.post_id
    WHERE fi.user_id=?::uuid AND (?::timestamptz IS NULL OR fi.created_at < ?::timestamptz)
    UNION
    SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id AS author_id
    FROM community_posts p JOIN user_follows f ON f.followee_id=p.student_id
    WHERE f.follower_id=?::uuid AND p.fanout_mode='PULL'
      AND (?::timestamptz IS NULL OR p.created_at < ?::timestamptz)
    UNION
    SELECT p.id,p.content,p.created_at,p.like_count,p.comment_count,p.student_id AS author_id
    FROM community_posts p WHERE p.student_id=?::uuid
      AND (?::timestamptz IS NULL OR p.created_at < ?::timestamptz)
   )
   SELECT c.id,c.content,c.created_at,c.like_count,c.comment_count,c.author_id,s.full_name AS author_name,s.headline,s.avatar_url,
   EXISTS(SELECT 1 FROM post_likes pl WHERE pl.post_id=c.id AND pl.user_id=?::uuid) AS liked
   FROM candidates c JOIN students s ON s.id=c.author_id
   ORDER BY c.created_at DESC,c.id DESC LIMIT ?
   """;
  return db.queryForList(sql,user.id(),cursor,cursor,user.id(),cursor,cursor,user.id(),cursor,cursor,user.id(),limit);
 }
}
@RestController
@RequestMapping("/api/v1")
class SocialApi {
 private final JdbcTemplate db; private final FeedService feed;
 SocialApi(JdbcTemplate db,FeedService feed){this.db=db;this.feed=feed;}
 private CampusStudent me(Authentication a){if(a==null||!(a.getPrincipal() instanceof CampusStudent s))throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sign in required");return s;}
 private void requireAdmin(CampusStudent s){if(!"ADMIN".equals(s.role()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator role required");}
 private Map<String,Object> profileRow(String id){var r=db.queryForList("select s.id,s.email,s.full_name,s.role,s.university_id,u.name as university_name,s.headline,s.bio,s.avatar_url from students s join universities u on u.id=s.university_id where s.id=?::uuid and s.account_status='ACTIVE'",id);if(r.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Profile not found");return r.get(0);}
 private Me toMe(Map<String,Object> x){return new Me(x.get("id").toString(),x.get("email").toString(),x.get("full_name").toString(),x.get("role").toString(),x.get("university_id").toString(),x.get("university_name").toString(),(String)x.get("headline"),(String)x.get("bio"),(String)x.get("avatar_url"));}
 @GetMapping("/me") Me me(Authentication a){return toMe(profileRow(me(a).id()));}
 @PatchMapping("/me") Me update(@Valid @RequestBody ProfilePatch p,Authentication a){var s=me(a);db.update("update students set full_name=?,headline=?,bio=?,avatar_url=?,updated_at=now() where id=?::uuid",p.fullName().trim(),p.headline()==null?"":p.headline(),p.bio()==null?"":p.bio(),p.avatarUrl()==null?"":p.avatarUrl(),s.id());return toMe(profileRow(s.id()));}
 @GetMapping("/profiles/{id}") Map<String,Object> profile(@PathVariable String id,Authentication a){var x=profileRow(id);var viewer=a!=null&&a.getPrincipal() instanceof CampusStudent s?s:null;if(viewer!=null&&!viewer.universityId().equals(x.get("university_id").toString()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);var visibility=db.queryForList("select profile_visibility from user_settings where user_id=?::uuid",id);if((viewer==null||!viewer.id().equals(id))&&!visibility.isEmpty()&&"PRIVATE".equals(visibility.get(0).get("profile_visibility")))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Profile not found");var result=new LinkedHashMap<String,Object>(x);result.put("followers",db.queryForObject("select count(*) from user_follows where followee_id=?::uuid",Long.class,id));result.put("following",db.queryForObject("select count(*) from user_follows where follower_id=?::uuid",Long.class,id));result.put("posts",db.queryForList("select id,content,created_at,like_count,comment_count from community_posts where student_id=?::uuid order by created_at desc limit 30",id));if(viewer!=null)result.put("followingByViewer",db.queryForObject("select exists(select 1 from user_follows where follower_id=?::uuid and followee_id=?::uuid)",Boolean.class,viewer.id(),id));return result;}
 @PostMapping("/users/{id}/follow") ResponseEntity<?> follow(@PathVariable String id,Authentication a){var s=me(a);if(s.id().equals(id))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Cannot follow yourself");var target=profileRow(id);if(!s.universityId().equals(target.get("university_id").toString()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);db.update("insert into user_follows(follower_id,followee_id) values(?::uuid,?::uuid) on conflict do nothing",s.id(),id);db.update("insert into feed_inbox(user_id,post_id,author_id,created_at) select ?::uuid,p.id,p.student_id,p.created_at from community_posts p where p.student_id=?::uuid and p.fanout_mode='PUSH' order by p.created_at desc limit 30 on conflict do nothing",s.id(),id);return ResponseEntity.noContent().build();}
 @DeleteMapping("/users/{id}/follow") ResponseEntity<?> unfollow(@PathVariable String id,Authentication a){db.update("delete from user_follows where follower_id=?::uuid and followee_id=?::uuid",me(a).id(),id);return ResponseEntity.noContent().build();}
 @GetMapping("/feed") List<Map<String,Object>> feed(Authentication a,@RequestParam(required=false)String before,@RequestParam(defaultValue="20")int size){return feed.page(me(a),before,size);}
 @PostMapping("/posts") ResponseEntity<Map<String,Object>> createPost(@Valid @RequestBody PostRequest r,Authentication a){return ResponseEntity.status(201).body(feed.publish(me(a),r.content().trim()));}
 @PostMapping("/posts/{id}/like") ResponseEntity<?> like(@PathVariable String id,Authentication a){var s=me(a);int changed=db.update("insert into post_likes(post_id,user_id) select p.id,?::uuid from community_posts p where p.id=?::uuid and p.university_id=?::uuid on conflict do nothing",s.id(),id,s.universityId());if(changed>0)db.update("update community_posts set like_count=like_count+1 where id=?::uuid",id);return ResponseEntity.noContent().build();}
 @DeleteMapping("/posts/{id}/like") ResponseEntity<?> unlike(@PathVariable String id,Authentication a){var s=me(a);int changed=db.update("delete from post_likes where post_id=?::uuid and user_id=?::uuid",id,s.id());if(changed>0)db.update("update community_posts set like_count=greatest(0,like_count-1) where id=?::uuid",id);return ResponseEntity.noContent().build();}
 @GetMapping("/posts/{id}/comments") List<Map<String,Object>> comments(@PathVariable String id,Authentication a){var s=me(a);return db.queryForList("select c.id,c.body,c.created_at,u.id as user_id,u.full_name,u.avatar_url from post_comments c join students u on u.id=c.user_id join community_posts p on p.id=c.post_id where c.post_id=?::uuid and p.university_id=?::uuid and c.deleted_at is null order by c.created_at asc limit 100",id,s.universityId());}
 @PostMapping("/posts/{id}/comments") ResponseEntity<Map<String,Object>> comment(@PathVariable String id,@Valid @RequestBody CommentRequest r,Authentication a){var s=me(a);String cid=UUID.randomUUID().toString();int n=db.update("insert into post_comments(id,post_id,user_id,body) select ?::uuid,p.id,?::uuid,? from community_posts p where p.id=?::uuid and p.university_id=?::uuid",cid,s.id(),r.body().trim(),id,s.universityId());if(n==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);db.update("update community_posts set comment_count=comment_count+1 where id=?::uuid",id);return ResponseEntity.status(201).body(Map.of("id",cid,"body",r.body(),"user_id",s.id(),"full_name",s.fullName()));}
 @GetMapping("/settings") Map<String,Object> settings(Authentication a){var s=me(a);db.update("insert into user_settings(user_id) values(?::uuid) on conflict do nothing",s.id());return db.queryForMap("select profile_visibility,message_privacy,email_notifications,push_notifications from user_settings where user_id=?::uuid",s.id());}
 @PatchMapping("/settings") Map<String,Object> settings(@RequestBody SettingsPatch p,Authentication a){var s=me(a);db.update("insert into user_settings(user_id) values(?::uuid) on conflict do nothing",s.id());if(p.profileVisibility()!=null){if(!Set.of("CAMPUS","PRIVATE").contains(p.profileVisibility()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);db.update("update user_settings set profile_visibility=? where user_id=?::uuid",p.profileVisibility(),s.id());}if(p.messagePrivacy()!=null){if(!Set.of("CAMPUS","FOLLOWING","NOBODY").contains(p.messagePrivacy()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);db.update("update user_settings set message_privacy=? where user_id=?::uuid",p.messagePrivacy(),s.id());}if(p.emailNotifications()!=null)db.update("update user_settings set email_notifications=? where user_id=?::uuid",p.emailNotifications(),s.id());if(p.pushNotifications()!=null)db.update("update user_settings set push_notifications=? where user_id=?::uuid",p.pushNotifications(),s.id());return settings(a);}
 @PostMapping("/conversations") ResponseEntity<Map<String,Object>> start(@Valid @RequestBody StartConversation r,Authentication a){var s=me(a);var recipient=profileRow(r.recipientId());if(!s.universityId().equals(recipient.get("university_id").toString()))throw new ResponseStatusException(HttpStatus.NOT_FOUND);var settings=db.queryForList("select message_privacy from user_settings where user_id=?::uuid",r.recipientId());if(!settings.isEmpty()){String privacy=settings.get(0).get("message_privacy").toString();if(privacy.equals("NOBODY")||(privacy.equals("FOLLOWING")&&db.queryForObject("select exists(select 1 from user_follows where follower_id=?::uuid and followee_id=?::uuid)",Boolean.class,r.recipientId(),s.id())==false))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"This user does not accept messages from you");}
  var found=db.queryForList("select c.id from conversations c join conversation_members m1 on m1.conversation_id=c.id and m1.user_id=?::uuid join conversation_members m2 on m2.conversation_id=c.id and m2.user_id=?::uuid where (select count(*) from conversation_members cm where cm.conversation_id=c.id)=2",s.id(),r.recipientId());String cid;if(found.isEmpty()){cid=UUID.randomUUID().toString();db.update("insert into conversations(id) values(?::uuid)",cid);db.update("insert into conversation_members(conversation_id,user_id) values(?::uuid,?::uuid),(?::uuid,?::uuid)",cid,s.id(),cid,r.recipientId());}else cid=found.get(0).get("id").toString();return ResponseEntity.ok(Map.of("conversationId",cid));}
 @GetMapping("/conversations") List<Map<String,Object>> conversations(Authentication a){var s=me(a);return db.queryForList("select c.id,c.last_message_at,(select u.full_name from conversation_members cm join students u on u.id=cm.user_id where cm.conversation_id=c.id and cm.user_id<>?::uuid limit 1) as other_user,(select dm.body from direct_messages dm where dm.conversation_id=c.id order by dm.created_at desc limit 1) as last_message from conversations c join conversation_members m on m.conversation_id=c.id where m.user_id=?::uuid order by c.last_message_at desc",s.id(),s.id());}
 @GetMapping("/conversations/{id}/messages") List<Map<String,Object>> messages(@PathVariable String id,Authentication a){var s=me(a);if(db.queryForObject("select count(*) from conversation_members where conversation_id=?::uuid and user_id=?::uuid",Integer.class,id,s.id())==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);db.update("update conversation_members set last_read_at=now() where conversation_id=?::uuid and user_id=?::uuid",id,s.id());return db.queryForList("select m.id,m.body,m.created_at,m.sender_id,u.full_name as sender_name from direct_messages m join students u on u.id=m.sender_id where m.conversation_id=?::uuid and m.deleted_at is null order by m.created_at asc limit 200",id);}
 @PostMapping("/conversations/{id}/messages") ResponseEntity<Map<String,Object>> send(@PathVariable String id,@Valid @RequestBody MessageRequest r,Authentication a){var s=me(a);if(db.queryForObject("select count(*) from conversation_members where conversation_id=?::uuid and user_id=?::uuid",Integer.class,id,s.id())==0)throw new ResponseStatusException(HttpStatus.NOT_FOUND);String mid=UUID.randomUUID().toString();db.update("insert into direct_messages(id,conversation_id,sender_id,body) values(?::uuid,?::uuid,?::uuid,?)",mid,id,s.id(),r.body().trim());db.update("update conversations set last_message_at=now() where id=?::uuid",id);return ResponseEntity.status(201).body(Map.of("id",mid,"body",r.body(),"sender_id",s.id(),"sender_name",s.fullName()));}
 @GetMapping("/admin/users") List<Map<String,Object>> users(Authentication a){requireAdmin(me(a));return db.queryForList("select id,email,full_name,role,account_status,created_at from students order by created_at desc limit 200");}
 @PostMapping("/admin/users/{id}/suspend") ResponseEntity<?> suspend(@PathVariable String id,@Valid @RequestBody AdminAction r,Authentication a){var admin=me(a);requireAdmin(admin);if(!Set.of("SUSPEND","REACTIVATE").contains(r.action()))throw new ResponseStatusException(HttpStatus.BAD_REQUEST);String status=r.action().equals("SUSPEND")?"SUSPENDED":"ACTIVE";db.update("update students set account_status=? where id=?::uuid",status,id);db.update("insert into moderation_actions(admin_id,target_user_id,action,reason) values(?::uuid,?::uuid,?,?)",admin.id(),id,r.action(),r.reason());return ResponseEntity.noContent().build();}
 @DeleteMapping("/admin/posts/{id}") ResponseEntity<?> removePost(@PathVariable String id,@Valid @RequestBody AdminAction r,Authentication a){var admin=me(a);requireAdmin(admin);db.update("insert into moderation_actions(admin_id,post_id,action,reason) values(?::uuid,?::uuid,'REMOVE_POST',?)",admin.id(),id,r.reason());db.update("delete from community_posts where id=?::uuid",id);return ResponseEntity.noContent().build();}
}
