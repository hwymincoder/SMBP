package com.hwymin.post.application.usecase;

import com.hwymin.post.domain.entity.Media;
import com.hwymin.post.domain.entity.Post;

import java.util.List;

public record PostDetails(Post post, List<Media> media) {
}
