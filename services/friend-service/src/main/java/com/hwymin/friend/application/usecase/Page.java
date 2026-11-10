package com.hwymin.friend.application.usecase;

import java.util.List;

public record Page<T>(List<T> items, String nextCursor) {
}
