package com.collegedaddy.service.feed;

import com.collegedaddy.repository.FeedRepository;
import org.springframework.stereotype.Component;

@Component
public class PushFanoutStrategy implements FeedDistributionStrategy {

  private final FeedRepository feed;

  public PushFanoutStrategy(FeedRepository f) {
    feed = f;
  }

  public String mode() {
    return "PUSH";
  }

  public void distribute(String post, String author) {
    feed.fanout(post, author);
  }
}
