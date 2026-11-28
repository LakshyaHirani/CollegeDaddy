package com.collegedaddy.service;

import com.collegedaddy.domain.CampusStudent;
import com.collegedaddy.repository.FeedRepository;
import com.collegedaddy.service.feed.FeedStrategyFactory;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FeedService {

  private final FeedRepository repository;
  private final FeedStrategyFactory strategies;

  public FeedService(FeedRepository r, FeedStrategyFactory f) {
    repository = r;
    strategies = f;
  }

  @Transactional
  public Map<String, Object> publish(CampusStudent u, String body) {
    String id = UUID.randomUUID().toString();
    var strategy = strategies.forFollowerCount(
      repository.followerCount(u.id())
    );
    repository.createPost(id, u.universityId(), u.id(), body, strategy.mode());
    strategy.distribute(id, u.id());
    return Map.of(
      "id",
      id,
      "content",
      body,
      "author_id",
      u.id(),
      "author_name",
      u.fullName(),
      "created_at",
      java.time.Instant.now().toString(),
      "like_count",
      0,
      "comment_count",
      0,
      "liked",
      false
    );
  }

  public List<Map<String, Object>> page(
    CampusStudent u,
    String before,
    int size
  ) {
    return repository.fetchFeed(
      u.id(),
      before,
      Math.min(50, Math.max(1, size))
    );
  }
}
