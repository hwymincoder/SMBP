package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.entity.Story;

public record StoryDetails(Story story, Media media) {
}
