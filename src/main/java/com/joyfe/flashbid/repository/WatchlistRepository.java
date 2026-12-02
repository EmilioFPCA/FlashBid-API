package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.WatchlistItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

public interface WatchlistRepository extends JpaRepository<WatchlistItem, Long> {

    List<WatchlistItem> findByUserId(Long userId);

    Optional<WatchlistItem> findByUserIdAndAuctionId(Long userId, Long auctionId);

    @Transactional
    void deleteByAuctionId(Long auctionId);
}
