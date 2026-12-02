package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.WatchlistResponse;
import com.joyfe.flashbid.exception.DuplicateResourceException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.WatchlistMapper;
import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import com.joyfe.flashbid.model.WatchlistItem;
import com.joyfe.flashbid.repository.WatchlistRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final UserService userService;
    private final AuctionService auctionService;
    private final WatchlistMapper watchlistMapper;

    public WatchlistService(
            WatchlistRepository watchlistRepository,
            UserService userService,
            AuctionService auctionService,
            WatchlistMapper watchlistMapper
    ) {
        this.watchlistRepository = watchlistRepository;
        this.userService = userService;
        this.auctionService = auctionService;
        this.watchlistMapper = watchlistMapper;
    }

    // TODO: Obtener userId del token JWT y añadir paginación con Pageable.
    public List<WatchlistResponse> findByUser(Long userId) {
        userService.getExistingUser(userId);
        return watchlistRepository.findByUserId(userId).stream()
                .map(item -> watchlistMapper.toResponse(
                        item,
                        auctionService.toEnrichedResponse(auctionService.getExistingAuction(item.auctionId()))
                ))
                .toList();
    }

    public WatchlistResponse add(Long userId, Long auctionId) {
        userService.getExistingUser(userId);
        Auction auction = auctionService.getExistingAuction(auctionId);

        if (auction.status() != AuctionStatus.SCHEDULED && auction.status() != AuctionStatus.ACTIVE) {
            throw new ResourceConflictException(
                    "Solo se pueden guardar en Watchlist subastas en estado SCHEDULED o ACTIVE"
            );
        }

        if (watchlistRepository.findByUserIdAndAuctionId(userId, auctionId).isPresent()) {
            throw new DuplicateResourceException("La subasta ya está guardada en tu Watchlist");
        }

        WatchlistItem saved = watchlistRepository.save(
                new WatchlistItem(watchlistRepository.nextId(), userId, auctionId, LocalDateTime.now())
        );

        return watchlistMapper.toResponse(saved, auctionService.toEnrichedResponse(auction));
    }

    public void remove(Long userId, Long auctionId) {
        userService.getExistingUser(userId);
        WatchlistItem item = watchlistRepository.findByUserIdAndAuctionId(userId, auctionId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "La subasta " + auctionId + " no está en la Watchlist del usuario " + userId
                ));

        watchlistRepository.deleteById(item.id());
    }
}
