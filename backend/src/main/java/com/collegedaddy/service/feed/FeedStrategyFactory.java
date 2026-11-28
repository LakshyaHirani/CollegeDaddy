package com.collegedaddy.service.feed;

import org.springframework.stereotype.Component;

@Component
public class FeedStrategyFactory {

  private static final int PUSH_LIMIT = 5000;
  private final PushFanoutStrategy push;
  private final PullFanoutStrategy pull;

  public FeedStrategyFactory(PushFanoutStrategy p, PullFanoutStrategy l) {
    push = p;
    pull = l;
  }

  public FeedDistributionStrategy forFollowerCount(int count) {
    return count > PUSH_LIMIT ? pull : push;
  }
}
