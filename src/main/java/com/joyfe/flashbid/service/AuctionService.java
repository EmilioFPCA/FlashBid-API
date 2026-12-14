package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuctionRequest;
import com.joyfe.flashbid.dto.AuctionResponse;
import com.joyfe.flashbid.dto.AuctionUpdateEvent;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.AuctionMapper;
import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import com.joyfe.flashbid.model.Category;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.BidRepository;
import com.joyfe.flashbid.repository.WatchlistRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class AuctionService {

    private static final int MAX_DURATION_SECONDS = 900; // 15 minutos
    private static final int MIN_DURATION_SECONDS = 60;  // 1 minuto

    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final WatchlistRepository watchlistRepository;
    private final UserService userService;
    private final CategoryService categoryService;
    private final AuctionMapper auctionMapper;
    private final AuctionEventPublisher eventPublisher;

    public AuctionService(
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            WatchlistRepository watchlistRepository,
            UserService userService,
            CategoryService categoryService,
            AuctionMapper auctionMapper,
            AuctionEventPublisher eventPublisher
    ) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
        this.userService = userService;
        this.categoryService = categoryService;
        this.auctionMapper = auctionMapper;
        this.eventPublisher = eventPublisher;
    }

    public List<AuctionResponse> findAll(AuctionStatus status, Long categoryId, String search) {
        closeExpiredAuctions();
        String q = search != null ? search.trim().toLowerCase() : "";
        return auctionRepository.findAll().stream()
                .filter(a -> status != null ? a.getStatus() == status : a.getStatus() != AuctionStatus.DRAFT)
                .filter(a -> categoryId == null
                        || a.getCategoryId().equals(categoryId)
                        || a.getSecondaryCategoryIds().contains(categoryId))
                .filter(a -> q.isEmpty()
                        || (a.getTitle() != null && a.getTitle().toLowerCase().contains(q))
                        || (a.getSubtitle() != null && a.getSubtitle().toLowerCase().contains(q))
                        || (a.getDescription() != null && a.getDescription().toLowerCase().contains(q)))
                .sorted(Comparator.comparing(Auction::getEndsAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toEnrichedResponse)
                .toList();
    }

    public Page<AuctionResponse> findAllPaged(AuctionStatus status, Long categoryId, String search, Pageable pageable) {
        List<AuctionResponse> all = findAll(status, categoryId, search);
        int start = (int) Math.min(pageable.getOffset(), all.size());
        int end = Math.min(start + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(start, end), pageable, all.size());
    }

    public AuctionResponse findById(Long id) {
        return toEnrichedResponse(getExistingAuction(id));
    }

    public List<AuctionResponse> findBySeller(Long sellerId, AuctionStatus status) {
        closeExpiredAuctions();
        userService.getExistingUser(sellerId);
        return auctionRepository.findBySellerId(sellerId).stream()
                .filter(a -> status == null || a.getStatus() == status)
                .map(this::toEnrichedResponse)
                .toList();
    }

    public AuctionResponse create(AuctionRequest request) {
        // TODO: Obtener sellerId del token JWT en lugar del body.
        User seller = userService.getExistingUser(request.sellerId());
        if (!seller.isActive()) {
            throw new InvalidOperationException("Tu cuenta está desactivada y no puedes crear subastas");
        }
        categoryService.getExistingCategory(request.categoryId());
        validateAuctionFields(request);

        Auction saved = auctionRepository.save(auctionMapper.toNewDraft(request));
        return toEnrichedResponse(saved);
    }

    public AuctionResponse update(Long id, AuctionRequest request) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.getStatus() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden editar subastas en estado DRAFT");
        }

        categoryService.getExistingCategory(request.categoryId());
        validateAuctionFields(request);

        existing.setTitle(request.title());
        existing.setSubtitle(request.subtitle());
        existing.setDescription(request.description());
        if (request.imageUrl() != null && !request.imageUrl().isBlank()) {
            existing.setImageUrl(request.imageUrl());
        }
        existing.setStartingPrice(request.startingPrice());
        existing.setCurrentPrice(request.startingPrice());
        existing.setDurationSeconds(request.durationSeconds());
        existing.setStartsAt(request.startsAt());
        existing.setCategoryId(request.categoryId());

        return toEnrichedResponse(auctionRepository.save(existing));
    }

    public AuctionResponse publish(Long id) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.getStatus() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden publicar subastas que estén en estado DRAFT");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean isScheduled = existing.getStartsAt() != null && existing.getStartsAt().isAfter(now);

        LocalDateTime startsAt = isScheduled ? existing.getStartsAt() : now;
        LocalDateTime endsAt = startsAt.plusSeconds(existing.getDurationSeconds());
        AuctionStatus newStatus = isScheduled ? AuctionStatus.SCHEDULED : AuctionStatus.ACTIVE;

        existing.setStartsAt(startsAt);
        existing.setEndsAt(endsAt);
        existing.setStatus(newStatus);

        AuctionResponse saved = toEnrichedResponse(auctionRepository.save(existing));
        eventPublisher.publish(new AuctionUpdateEvent(
                "AUCTION_PUBLISHED",
                saved.id(),
                saved.currentPrice(),
                saved.minNextBid(),
                saved.bidCount(),
                saved.winnerUsername(),
                saved.endsAt(),
                saved.status(),
                false,
                null
        ));
        return saved;
    }

    public void delete(Long id) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.getStatus() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden eliminar subastas en estado DRAFT");
        }

        watchlistRepository.deleteByAuctionId(id);
        auctionRepository.deleteById(id);
    }

    @Transactional
    public AuctionResponse cancel(Long id) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) tiene rol ADMIN.
        if (existing.getStatus() == AuctionStatus.ENDED || existing.getStatus() == AuctionStatus.CANCELLED) {
            throw new ResourceConflictException("No se puede cancelar una subasta que ya está finalizada o cancelada");
        }

        int bidCount = bidRepository.findByAuctionId(existing.getId()).size();
        if (existing.getStatus() == AuctionStatus.ACTIVE && bidCount > 0 && existing.getWinnerId() != null) {
            userService.refundOutbidLeader(existing.getWinnerId(), existing.getCurrentPrice());
        }

        existing.setWinnerId(null);
        existing.setStatus(AuctionStatus.CANCELLED);
        existing.setEndsAt(LocalDateTime.now());
        watchlistRepository.deleteByAuctionId(id);

        AuctionResponse saved = toEnrichedResponse(auctionRepository.save(existing));
        eventPublisher.publish(new AuctionUpdateEvent(
                "AUCTION_CANCELLED",
                saved.id(),
                saved.currentPrice(),
                saved.minNextBid(),
                saved.bidCount(),
                null,
                saved.endsAt(),
                saved.status(),
                false,
                null
        ));
        return saved;
    }

    @Scheduled(fixedDelay = 5000)
    public void closeExpiredAuctions() {
        LocalDateTime now = LocalDateTime.now();
        List<Auction> active = auctionRepository.findByStatus(AuctionStatus.ACTIVE);
        for (Auction auction : active) {
            if (auction.getEndsAt() != null && !auction.getEndsAt().isAfter(now)) {
                auction.setStatus(AuctionStatus.ENDED);
                Auction savedEntity = auctionRepository.save(auction);
                int bidCount = bidRepository.findByAuctionId(savedEntity.getId()).size();
                if (bidCount > 0 && savedEntity.getWinnerId() != null) {
                    userService.settleAuctionWin(
                            savedEntity.getWinnerId(),
                            savedEntity.getSellerId(),
                            savedEntity.getCurrentPrice()
                    );
                }
                AuctionResponse saved = toEnrichedResponse(savedEntity);
                eventPublisher.publish(new AuctionUpdateEvent(
                        "AUCTION_ENDED",
                        saved.id(),
                        saved.currentPrice(),
                        saved.minNextBid(),
                        saved.bidCount(),
                        saved.winnerUsername(),
                        saved.endsAt(),
                        saved.status(),
                        false,
                        null
                ));
            }
        }
    }

    public Auction getExistingAuction(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subasta no encontrada con id: " + id));
    }

    public AuctionResponse toEnrichedResponse(Auction auction) {
        User seller = userService.getExistingUser(auction.getSellerId());
        Category category = categoryService.getExistingCategory(auction.getCategoryId());
        String winnerUsername = auction.getWinnerId() != null
                ? userService.getExistingUser(auction.getWinnerId()).getUsername()
                : null;
        int bidCount = bidRepository.findByAuctionId(auction.getId()).size();
        BigDecimal minNextBid = calculateMinNextBid(auction, bidCount);

        List<String> secondaryCategoryNames = auction.getSecondaryCategoryIds().stream()
                .map(id -> categoryService.getExistingCategory(id).getName())
                .sorted()
                .toList();

        return auctionMapper.toResponse(
                auction,
                minNextBid,
                seller.getUsername(),
                category.getName(),
                secondaryCategoryNames,
                winnerUsername,
                bidCount
        );
    }

    public BigDecimal calculateMinNextBid(Auction auction, int bidCount) {
        if (bidCount == 0) {
            return auction.getStartingPrice();
        }
        return auction.getCurrentPrice().add(calculateMinIncrement(auction.getStartingPrice()));
    }

    public BigDecimal calculateMinIncrement(BigDecimal startingPrice) {
        BigDecimal onePercent = startingPrice.multiply(new BigDecimal("0.01"));
        double value = onePercent.doubleValue();

        if (value < 1.0) {
            BigDecimal rounded = onePercent.setScale(1, RoundingMode.HALF_UP);
            return rounded.max(new BigDecimal("0.10"));
        }
        if (value < 10.0) {
            return onePercent.setScale(0, RoundingMode.HALF_UP);
        }
        BigDecimal tens = onePercent.divide(BigDecimal.TEN, 0, RoundingMode.HALF_UP)
                .multiply(BigDecimal.TEN);
        return tens.setScale(2, RoundingMode.UNNECESSARY);
    }

    private void validateAuctionFields(AuctionRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new InvalidOperationException("El título de la subasta es obligatorio");
        }
        if (request.startingPrice() == null || request.startingPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("El precio de salida debe ser mayor que 0");
        }
        if (request.durationSeconds() < MIN_DURATION_SECONDS || request.durationSeconds() > MAX_DURATION_SECONDS) {
            throw new InvalidOperationException("La duración debe estar entre 60 y 900 segundos (máximo 15 minutos)");
        }
    }
}
