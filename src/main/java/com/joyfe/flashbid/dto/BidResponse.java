package com.joyfe.flashbid.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BidResponse(
        Long id,
        BigDecimal amount,
        Long auctionId,
        String auctionTitle,
        Long bidderId,
        String bidderUsername,
        LocalDateTime createdAt
) {
}
