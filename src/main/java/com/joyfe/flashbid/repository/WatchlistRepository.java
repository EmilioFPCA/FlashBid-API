package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.WatchlistItem;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends Repository<WatchlistItem, Long> {

    Long nextId();

    List<WatchlistItem> findByUserId(Long userId);

    Optional<WatchlistItem> findByUserIdAndAuctionId(Long userId, Long auctionId);

    void deleteByAuctionId(Long auctionId);
}
