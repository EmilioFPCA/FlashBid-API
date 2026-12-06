package com.joyfe.flashbid.dto;

import com.joyfe.flashbid.model.AuctionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AuctionResponse(
        Long id,
        String title,
        String subtitle,
        String description,
        String imageUrl,
        BigDecimal startingPrice,
        BigDecimal currentPrice,
        BigDecimal minNextBid,
        int durationSeconds,
        AuctionStatus status,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        Long sellerId,
        String sellerUsername,
        Long categoryId,
        String categoryName,
        List<String> secondaryCategoryNames,
        Long winnerId,
        String winnerUsername,
        int bidCount,
        LocalDateTime createdAt
) {
}
