package com.joyfe.flashbid.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record Bid(
        Long id,
        BigDecimal amount,
        Long auctionId,
        Long bidderId,
        LocalDateTime createdAt
) {
}
