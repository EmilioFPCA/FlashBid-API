package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.BidRequest;
import com.joyfe.flashbid.dto.BidResponse;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.BidMapper;
import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import com.joyfe.flashbid.model.Bid;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.BidRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class BidService {

    private static final long ANTI_SNIPING_THRESHOLD_SECONDS = 30;
    private static final long ANTI_SNIPING_EXTENSION_SECONDS = 10;

    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final AuctionService auctionService;
    private final UserService userService;
    private final BidMapper bidMapper;

    public BidService(
            BidRepository bidRepository,
            AuctionRepository auctionRepository,
            AuctionService auctionService,
            UserService userService,
            BidMapper bidMapper
    ) {
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.userService = userService;
        this.bidMapper = bidMapper;
    }

    // TODO: Añadir paginación con Pageable.
    public List<BidResponse> findByAuction(Long auctionId) {
        auctionService.getExistingAuction(auctionId);
        return bidRepository.findByAuctionId(auctionId).stream()
                .sorted(Comparator.comparing(Bid::createdAt).reversed())
                .map(this::toEnrichedResponse)
                .toList();
    }

    public List<BidResponse> findByBidder(Long bidderId) {
        userService.getExistingUser(bidderId);
        return bidRepository.findByBidderId(bidderId).stream()
                .sorted(Comparator.comparing(Bid::createdAt).reversed())
                .map(this::toEnrichedResponse)
                .toList();
    }

    public BidResponse findById(Long id) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Puja no encontrada con id: " + id));
        return toEnrichedResponse(bid);
    }

    // TODO: Al usar BD, proteger con @Lock(LockModeType.PESSIMISTIC_WRITE) para concurrencia.
    public synchronized BidResponse placeBid(Long auctionId, BidRequest request) {
        Auction auction = auctionService.getExistingAuction(auctionId);
        if (auction.status() != AuctionStatus.ACTIVE) {
            throw new ResourceConflictException("Solo se puede pujar en subastas en estado ACTIVE");
        }

        LocalDateTime now = LocalDateTime.now();
        if (auction.endsAt() != null && !auction.endsAt().isAfter(now)) {
            throw new ResourceConflictException("La subasta ya ha finalizado su tiempo");
        }

        // TODO: Obtener bidderId del token JWT en lugar del body.
        User bidder = userService.getExistingUser(request.bidderId());
        if (!bidder.active()) {
            throw new InvalidOperationException("Tu cuenta está desactivada y no puedes pujar");
        }
        if (auction.sellerId().equals(bidder.id())) {
            throw new InvalidOperationException("El vendedor no puede pujar en su propia subasta");
        }

        int currentBidCount = bidRepository.findByAuctionId(auctionId).size();
        BigDecimal minAllowed = auctionService.calculateMinNextBid(auction, currentBidCount);

        if (request.amount() == null || request.amount().compareTo(minAllowed) < 0) {
            throw new InvalidOperationException(
                    "La puja mínima permitida es " + minAllowed + " €"
            );
        }

        // Regla anti-sniping: si quedan <= 30 segundos, extender +10 segundos
        LocalDateTime updatedEndsAt = auction.endsAt();
        if (updatedEndsAt != null) {
            long secondsLeft = Duration.between(now, updatedEndsAt).getSeconds();
            if (secondsLeft <= ANTI_SNIPING_THRESHOLD_SECONDS) {
                updatedEndsAt = updatedEndsAt.plusSeconds(ANTI_SNIPING_EXTENSION_SECONDS);
            }
        }

        Bid savedBid = bidRepository.save(new Bid(
                bidRepository.nextId(),
                request.amount(),
                auctionId,
                bidder.id(),
                now
        ));

        Auction updatedAuction = new Auction(
                auction.id(),
                auction.title(),
                auction.subtitle(),
                auction.description(),
                auction.imageUrl(),
                auction.startingPrice(),
                request.amount(),
                auction.durationSeconds(),
                auction.status(),
                auction.startsAt(),
                updatedEndsAt,
                auction.sellerId(),
                auction.categoryId(),
                bidder.id(),
                auction.createdAt()
        );
        auctionRepository.save(updatedAuction);

        // TODO: Emitir evento WebSocket STOMP a /topic/auctions/{auctionId} y /topic/auctions.
        return toEnrichedResponse(savedBid);
    }

    private BidResponse toEnrichedResponse(Bid bid) {
        Auction auction = auctionService.getExistingAuction(bid.auctionId());
        User bidder = userService.getExistingUser(bid.bidderId());
        return bidMapper.toResponse(bid, auction.title(), bidder.username());
    }
}
