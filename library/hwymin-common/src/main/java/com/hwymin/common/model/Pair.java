package com.hwymin.common.model;

/**
 * @author Hà Văn Huy
 * @since 29/04/2026
 */
public record Pair<L, R>(L left, R right) {
    
    public static <L, R> Pair<L, R> of(L left, R right) {
        return new Pair<>(left, right);
    }
}
