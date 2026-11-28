package com.collegedaddy.service.feed;

import org.springframework.stereotype.Component;

@Component
public class PullFanoutStrategy implements FeedDistributionStrategy {

  public String mode() {
    return "PULL";
  }

  public void distribute(String post, String author) {
    /* No inbox writes: merge followed-author posts at feed read time. */
  }
}
