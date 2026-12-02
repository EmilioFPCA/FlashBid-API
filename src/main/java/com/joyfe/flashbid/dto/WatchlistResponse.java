package com.joyfe.flashbid.dto;

import java.time.LocalDateTime;

public record WatchlistResponse(
        Long id,
        Long userId,
        AuctionResponse auction,
        LocalDateTime createdAt
) {
}
