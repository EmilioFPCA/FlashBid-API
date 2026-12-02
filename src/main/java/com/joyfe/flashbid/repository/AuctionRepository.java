package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuctionRepository extends JpaRepository<Auction, Long> {

    List<Auction> findBySellerId(Long sellerId);

    List<Auction> findByCategoryId(Long categoryId);

    List<Auction> findByStatus(AuctionStatus status);
}
