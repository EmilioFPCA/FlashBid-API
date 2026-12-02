package com.joyfe.flashbid.controller;

import com.joyfe.flashbid.dto.BidRequest;
import com.joyfe.flashbid.dto.BidResponse;
import com.joyfe.flashbid.service.BidService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class BidController {

    private final BidService bidService;

    public BidController(BidService bidService) {
        this.bidService = bidService;
    }

    @GetMapping("/auctions/{auctionId}/bids")
    public List<BidResponse> findByAuction(@PathVariable Long auctionId) {
        return bidService.findByAuction(auctionId);
    }

    @PostMapping("/auctions/{auctionId}/bids")
    public ResponseEntity<BidResponse> placeBid(
            @PathVariable Long auctionId,
            @RequestBody BidRequest request
    ) {
        BidResponse created = bidService.placeBid(auctionId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/bids/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping("/bids/{id}")
    public BidResponse findById(@PathVariable Long id) {
        return bidService.findById(id);
    }

    @GetMapping("/users/{userId}/bids")
    public List<BidResponse> findByBidder(@PathVariable Long userId) {
        return bidService.findByBidder(userId);
    }
}
