package com.joyfe.flashbid.controller;

import com.joyfe.flashbid.dto.WatchlistResponse;
import com.joyfe.flashbid.service.WatchlistService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users/{userId}/watchlist")
public class WatchlistController {

    private final WatchlistService watchlistService;

    public WatchlistController(WatchlistService watchlistService) {
        this.watchlistService = watchlistService;
    }

    @GetMapping
    public List<WatchlistResponse> findByUser(@PathVariable Long userId) {
        return watchlistService.findByUser(userId);
    }

    @PostMapping("/{auctionId}")
    public ResponseEntity<WatchlistResponse> add(
            @PathVariable Long userId,
            @PathVariable Long auctionId
    ) {
        WatchlistResponse created = watchlistService.add(userId, auctionId);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().build().toUri();
        return ResponseEntity.created(location).body(created);
    }

    @DeleteMapping("/{auctionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long userId, @PathVariable Long auctionId) {
        watchlistService.remove(userId, auctionId);
    }
}
