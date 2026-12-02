package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Bid;

import java.util.List;

public interface BidRepository extends Repository<Bid, Long> {

    Long nextId();

    List<Bid> findByAuctionId(Long auctionId);

    List<Bid> findByBidderId(Long bidderId);
}
