package com.joyfe.flashbid.model;

import java.time.LocalDateTime;

public record WatchlistItem(
        Long id,
        Long userId,
        Long auctionId,
        LocalDateTime createdAt
) {
}
