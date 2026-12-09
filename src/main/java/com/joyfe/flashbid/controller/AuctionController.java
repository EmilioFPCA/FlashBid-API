package com.joyfe.flashbid.controller;

import com.joyfe.flashbid.dto.AuctionRequest;
import com.joyfe.flashbid.dto.AuctionResponse;
import com.joyfe.flashbid.model.AuctionStatus;
import com.joyfe.flashbid.service.AuctionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @GetMapping("/auctions")
    public List<AuctionResponse> findAll(
            @RequestParam(required = false) AuctionStatus status,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search
    ) {
        return auctionService.findAll(status, categoryId, search);
    }

    @GetMapping("/auctions/{id}")
    public AuctionResponse findById(@PathVariable Long id) {
        return auctionService.findById(id);
    }

    @PostMapping("/auctions")
    public ResponseEntity<AuctionResponse> create(@RequestBody AuctionRequest request) {
        AuctionResponse created = auctionService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/auctions/{id}")
    public AuctionResponse update(@PathVariable Long id, @RequestBody AuctionRequest request) {
        return auctionService.update(id, request);
    }

    @PatchMapping("/auctions/{id}/publish")
    public AuctionResponse publish(@PathVariable Long id) {
        return auctionService.publish(id);
    }

    @PatchMapping("/auctions/{id}/cancel")
    public AuctionResponse cancel(@PathVariable Long id) {
        return auctionService.cancel(id);
    }

    @DeleteMapping("/auctions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        auctionService.delete(id);
    }

    @GetMapping("/users/{userId}/auctions")
    public List<AuctionResponse> findBySeller(
            @PathVariable Long userId,
            @RequestParam(required = false) AuctionStatus status
    ) {
        return auctionService.findBySeller(userId, status);
    }
}
