package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.BidResponse;
import com.joyfe.flashbid.model.Bid;
import org.springframework.stereotype.Component;

@Component
public class BidMapper {

    public BidResponse toResponse(Bid bid, String auctionTitle, String bidderUsername) {
        return new BidResponse(
                bid.getId(),
                bid.getAmount(),
                bid.getAuctionId(),
                auctionTitle,
                bid.getBidderId(),
                bidderUsername,
                bid.getCreatedAt()
        );
    }
}
