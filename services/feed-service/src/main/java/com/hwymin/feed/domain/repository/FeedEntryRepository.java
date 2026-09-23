package com.hwymin.feed.domain.repository;

import com.hwymin.feed.domain.entity.FeedEntry;
import com.hwymin.feed.domain.entity.FeedEntryId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedEntryRepository extends JpaRepository<FeedEntry, FeedEntryId> {
}
