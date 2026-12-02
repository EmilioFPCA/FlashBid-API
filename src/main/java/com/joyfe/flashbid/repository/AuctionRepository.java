package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;

import java.util.List;

public interface AuctionRepository extends Repository<Auction, Long> {

    Long nextId();

    List<Auction> findBySellerId(Long sellerId);

    List<Auction> findByCategoryId(Long categoryId);

    List<Auction> findByStatus(AuctionStatus status);
}
