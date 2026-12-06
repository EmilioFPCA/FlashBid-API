package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.AuctionRequest;
import com.joyfe.flashbid.dto.AuctionResponse;
import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AuctionMapper {

    private static final String DEFAULT_IMAGE_URL =
            "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80";

    public Auction toNewDraft(AuctionRequest request) {
        String imageUrl = (request.imageUrl() == null || request.imageUrl().isBlank())
                ? DEFAULT_IMAGE_URL
                : request.imageUrl();

        Auction auction = new Auction(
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
        if (request.secondaryCategoryIds() != null) {
            Set<Long> secondary = request.secondaryCategoryIds().stream()
                    .filter(Objects::nonNull)
                    .filter(id -> !id.equals(request.categoryId()))
                    .collect(Collectors.toSet());
            auction.setSecondaryCategoryIds(secondary);
        }
        return auction;
    }

    public AuctionResponse toResponse(
            Auction auction,
            BigDecimal minNextBid,
            String sellerUsername,
            String categoryName,
            List<String> secondaryCategoryNames,
            String winnerUsername,
            int bidCount
    ) {
        return new AuctionResponse(
                auction.getId(),
                auction.getTitle(),
                auction.getSubtitle(),
                auction.getDescription(),
                auction.getImageUrl(),
                auction.getStartingPrice(),
                auction.getCurrentPrice(),
                minNextBid,
                auction.getDurationSeconds(),
                auction.getStatus(),
                auction.getStartsAt(),
                auction.getEndsAt(),
                auction.getSellerId(),
                sellerUsername,
                auction.getCategoryId(),
                categoryName,
                secondaryCategoryNames,
                auction.getWinnerId(),
                winnerUsername,
                bidCount,
                auction.getCreatedAt()
        );
    }
}
