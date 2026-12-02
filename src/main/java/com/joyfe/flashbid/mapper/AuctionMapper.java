package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.AuctionRequest;
import com.joyfe.flashbid.dto.AuctionResponse;
import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class AuctionMapper {

    private static final String DEFAULT_IMAGE_URL =
            "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80";

    public Auction toNewDraft(Long id, AuctionRequest request) {
        String imageUrl = (request.imageUrl() == null || request.imageUrl().isBlank())
                ? DEFAULT_IMAGE_URL
                : request.imageUrl();

        return new Auction(
                id,
                request.title(),
                request.subtitle(),
                request.description(),
                imageUrl,
                request.startingPrice(),
                request.startingPrice(),
                request.durationSeconds(),
                AuctionStatus.DRAFT,
                request.startsAt(),
                null,
                request.sellerId(),
                request.categoryId(),
                null,
                LocalDateTime.now()
        );
    }

    public AuctionResponse toResponse(
            Auction auction,
            BigDecimal minNextBid,
            String sellerUsername,
            String categoryName,
            String winnerUsername,
            int bidCount
    ) {
        return new AuctionResponse(
                auction.id(),
                auction.title(),
                auction.subtitle(),
                auction.description(),
                auction.imageUrl(),
                auction.startingPrice(),
                auction.currentPrice(),
                minNextBid,
                auction.durationSeconds(),
                auction.status(),
                auction.startsAt(),
                auction.endsAt(),
                auction.sellerId(),
                sellerUsername,
                auction.categoryId(),
                categoryName,
                auction.winnerId(),
                winnerUsername,
                bidCount,
                auction.createdAt()
        );
    }
}
