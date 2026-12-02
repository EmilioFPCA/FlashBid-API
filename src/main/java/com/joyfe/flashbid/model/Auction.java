package com.joyfe.flashbid.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Auction(
        Long id,
        String title,
        String subtitle,
        String description,
        String imageUrl,
        BigDecimal startingPrice,
        BigDecimal currentPrice,
        int durationSeconds,
        AuctionStatus status,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Long sellerId,
        Long categoryId,
        Long winnerId,
        LocalDateTime createdAt
) {
}
