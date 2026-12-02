package com.joyfe.flashbid.mapper;

import com.joyfe.flashbid.dto.AuctionResponse;
import com.joyfe.flashbid.dto.WatchlistResponse;
import com.joyfe.flashbid.model.WatchlistItem;
import org.springframework.stereotype.Component;

@Component
public class WatchlistMapper {

    public WatchlistResponse toResponse(WatchlistItem item, AuctionResponse auctionResponse) {
        return new WatchlistResponse(
                item.getId(),
                item.getUserId(),
                auctionResponse,
                item.getCreatedAt()
        );
    }
}
