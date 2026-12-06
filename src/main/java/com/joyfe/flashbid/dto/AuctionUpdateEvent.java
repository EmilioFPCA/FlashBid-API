package com.joyfe.flashbid.dto;

import com.joyfe.flashbid.model.AuctionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AuctionUpdateEvent(
        String eventType,
        Long auctionId,
        BigDecimal currentPrice,
        BigDecimal minNextBid,
        int bidCount,
        String winnerUsername,
        LocalDateTime endsAt,
        AuctionStatus status,
        boolean extendedAntiSniping,
        BidResponse latestBid
) {
}
