package com.joyfe.flashbid.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bids")
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(name = "auction_id", nullable = false)
    private Long auctionId;

    @Column(name = "bidder_id", nullable = false)
    private Long bidderId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Bid() {
    }

    public Bid(BigDecimal amount, Long auctionId, Long bidderId, LocalDateTime createdAt) {
        this.amount = amount;
        this.auctionId = auctionId;
        this.bidderId = bidderId;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public BigDecimal getAmount() { return amount; }
    public Long getAuctionId() { return auctionId; }
    public Long getBidderId() { return bidderId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
