package com.joyfe.flashbid.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

// TODO: Cuando tengamos JWT, sellerId se obtendrá del token en lugar de venir en el body.
public record AuctionRequest(
        String title,
        String subtitle,
        String description,
        String imageUrl,
        BigDecimal startingPrice,
        int durationSeconds,
        LocalDateTime startsAt,
        Long sellerId,
        Long categoryId,
        List<Long> secondaryCategoryIds
) {
}
