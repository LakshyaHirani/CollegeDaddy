package com.collegedaddy.service.feed;

public interface FeedDistributionStrategy {
  String mode();
  void distribute(String postId, String authorId);
}
