package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuctionUpdateEvent;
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
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final AuctionEventPublisher eventPublisher;

    public BidService(
            BidRepository bidRepository,
            AuctionRepository auctionRepository,
            AuctionService auctionService,
            UserService userService,
            BidMapper bidMapper,
            AuctionEventPublisher eventPublisher
    ) {
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.auctionService = auctionService;
        this.userService = userService;
        this.bidMapper = bidMapper;
        this.eventPublisher = eventPublisher;
    }

    // TODO: Añadir paginación con Pageable.
    public List<BidResponse> findByAuction(Long auctionId) {
        auctionService.getExistingAuction(auctionId);
        return bidRepository.findByAuctionId(auctionId).stream()
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(this::toEnrichedResponse)
                .toList();
    }

    public List<BidResponse> findByBidder(Long bidderId) {
        userService.getExistingUser(bidderId);
        return bidRepository.findByBidderId(bidderId).stream()
                .sorted(Comparator.comparing(Bid::getCreatedAt).reversed())
                .map(this::toEnrichedResponse)
                .toList();
    }

    public BidResponse findById(Long id) {
        Bid bid = bidRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Puja no encontrada con id: " + id));
        return toEnrichedResponse(bid);
    }

    @Transactional
    public synchronized BidResponse placeBid(Long auctionId, BidRequest request) {
        Auction auction = auctionService.getExistingAuction(auctionId);
        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ResourceConflictException("Solo se puede pujar en subastas en estado ACTIVE");
        }

        LocalDateTime now = LocalDateTime.now();
        if (auction.getEndsAt() != null && !auction.getEndsAt().isAfter(now)) {
            throw new ResourceConflictException("La subasta ya ha finalizado su tiempo");
        }

        // TODO: Obtener bidderId del token JWT en lugar del body.
        User bidder = userService.getExistingUser(request.bidderId());
        if (!bidder.isActive()) {
            throw new InvalidOperationException("Tu cuenta está desactivada y no puedes pujar");
        }
        if (auction.getSellerId().equals(bidder.getId())) {
            throw new InvalidOperationException("El vendedor no puede pujar en su propia subasta");
        }

        int currentBidCount = bidRepository.findByAuctionId(auctionId).size();
        BigDecimal minAllowed = auctionService.calculateMinNextBid(auction, currentBidCount);

        if (request.amount() == null || request.amount().compareTo(minAllowed) < 0) {
            throw new InvalidOperationException(
                    "La puja mínima permitida es " + minAllowed + " €"
            );
        }

        // Gestión de saldo (retener al nuevo postor y liberar al líder anterior superado)
        Long previousWinnerId = currentBidCount > 0 ? auction.getWinnerId() : null;
        BigDecimal previousAmount = auction.getCurrentPrice();

        if (previousWinnerId != null && previousWinnerId.equals(bidder.getId())) {
            // El mismo líder sube su puja: solo retenemos la diferencia
            BigDecimal delta = request.amount().subtract(previousAmount);
            userService.reserveForBid(bidder, delta);
        } else {
            // Nuevo líder: retenemos el importe completo y devolvemos al líder anterior
            userService.reserveForBid(bidder, request.amount());
            if (previousWinnerId != null) {
                userService.refundOutbidLeader(previousWinnerId, previousAmount);
            }
        }

        // Regla anti-sniping: si quedan < 30 s, sumar hasta +10 s sin superar nunca los 30 s restantes
        LocalDateTime updatedEndsAt = auction.getEndsAt();
        boolean extendedAntiSniping = false;
        if (updatedEndsAt != null) {
            LocalDateTime maxAllowedEndsAt = now.plusSeconds(ANTI_SNIPING_THRESHOLD_SECONDS);
            if (updatedEndsAt.isBefore(maxAllowedEndsAt)) {
                LocalDateTime candidateEndsAt = updatedEndsAt.plusSeconds(ANTI_SNIPING_EXTENSION_SECONDS);
                updatedEndsAt = candidateEndsAt.isAfter(maxAllowedEndsAt) ? maxAllowedEndsAt : candidateEndsAt;
                extendedAntiSniping = true;
            }
        }

        Bid savedBid = bidRepository.save(new Bid(request.amount(), auctionId, bidder.getId(), now));

        auction.setCurrentPrice(request.amount());
        auction.setWinnerId(bidder.getId());
        auction.setEndsAt(updatedEndsAt);
        auctionRepository.save(auction);

        int newBidCount = currentBidCount + 1;
        BigDecimal nextMinBid = auctionService.calculateMinNextBid(auction, newBidCount);
        BidResponse response = toEnrichedResponse(savedBid);

        eventPublisher.publish(new AuctionUpdateEvent(
                "NEW_BID",
                auctionId,
                auction.getCurrentPrice(),
                nextMinBid,
                newBidCount,
                bidder.getUsername(),
                auction.getEndsAt(),
                auction.getStatus(),
                extendedAntiSniping,
                response
        ));

        return response;
    }

    private BidResponse toEnrichedResponse(Bid bid) {
        Auction auction = auctionService.getExistingAuction(bid.getAuctionId());
        User bidder = userService.getExistingUser(bid.getBidderId());
        return bidMapper.toResponse(bid, auction.getTitle(), bidder.getUsername());
    }
}
