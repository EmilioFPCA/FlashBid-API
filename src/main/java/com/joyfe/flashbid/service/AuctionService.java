package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.AuctionRequest;
import com.joyfe.flashbid.dto.AuctionResponse;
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
import org.springframework.stereotype.Service;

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

    public AuctionService(
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            WatchlistRepository watchlistRepository,
            UserService userService,
            CategoryService categoryService,
            AuctionMapper auctionMapper
    ) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
        this.userService = userService;
        this.categoryService = categoryService;
        this.auctionMapper = auctionMapper;
    }

    // TODO: Añadir paginación con Pageable cuando integremos Spring Data.
    public List<AuctionResponse> findAll(AuctionStatus status, Long categoryId, String search) {
        return auctionRepository.findAll().stream()
                // DRAFT es privado del vendedor: nunca sale en el catálogo público si no se filtra explícitamente
                .filter(a -> status != null ? a.status() == status : a.status() != AuctionStatus.DRAFT)
                .filter(a -> categoryId == null || a.categoryId().equals(categoryId))
                .filter(a -> search == null || search.isBlank()
                        || a.title().toLowerCase().contains(search.toLowerCase()))
                .sorted(Comparator.comparing(Auction::endsAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toEnrichedResponse)
                .toList();
    }

    public AuctionResponse findById(Long id) {
        return toEnrichedResponse(getExistingAuction(id));
    }

    public List<AuctionResponse> findBySeller(Long sellerId, AuctionStatus status) {
        userService.getExistingUser(sellerId);
        return auctionRepository.findBySellerId(sellerId).stream()
                .filter(a -> status == null || a.status() == status)
                .map(this::toEnrichedResponse)
                .toList();
    }

    public AuctionResponse create(AuctionRequest request) {
        // TODO: Obtener sellerId del token JWT en lugar del body.
        User seller = userService.getExistingUser(request.sellerId());
        if (!seller.active()) {
            throw new InvalidOperationException("Tu cuenta está desactivada y no puedes crear subastas");
        }
        categoryService.getExistingCategory(request.categoryId());
        validateAuctionFields(request);

        Auction saved = auctionRepository.save(auctionMapper.toNewDraft(auctionRepository.nextId(), request));
        return toEnrichedResponse(saved);
    }

    public AuctionResponse update(Long id, AuctionRequest request) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.status() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden editar subastas en estado DRAFT");
        }

        categoryService.getExistingCategory(request.categoryId());
        validateAuctionFields(request);

        String imageUrl = (request.imageUrl() == null || request.imageUrl().isBlank())
                ? existing.imageUrl()
                : request.imageUrl();

        Auction updated = new Auction(
                existing.id(),
                request.title(),
                request.subtitle(),
                request.description(),
                imageUrl,
                request.startingPrice(),
                request.startingPrice(),
                request.durationSeconds(),
                AuctionStatus.DRAFT,
                request.startsAt(),
                null,
                existing.sellerId(),
                request.categoryId(),
                null,
                existing.createdAt()
        );
        return toEnrichedResponse(auctionRepository.save(updated));
    }

    public AuctionResponse publish(Long id) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.status() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden publicar subastas que estén en estado DRAFT");
        }

        LocalDateTime now = LocalDateTime.now();
        boolean isScheduled = existing.startsAt() != null && existing.startsAt().isAfter(now);

        LocalDateTime startsAt = isScheduled ? existing.startsAt() : now;
        LocalDateTime endsAt = startsAt.plusSeconds(existing.durationSeconds());
        AuctionStatus newStatus = isScheduled ? AuctionStatus.SCHEDULED : AuctionStatus.ACTIVE;

        Auction published = new Auction(
                existing.id(),
                existing.title(),
                existing.subtitle(),
                existing.description(),
                existing.imageUrl(),
                existing.startingPrice(),
                existing.currentPrice(),
                existing.durationSeconds(),
                newStatus,
                startsAt,
                endsAt,
                existing.sellerId(),
                existing.categoryId(),
                existing.winnerId(),
                existing.createdAt()
        );

        // TODO: Emitir evento STOMP por /topic/auctions al publicar.
        return toEnrichedResponse(auctionRepository.save(published));
    }

    public void delete(Long id) {
        Auction existing = getExistingAuction(id);
        // TODO: Verificar que el usuario autenticado (JWT) es el propietario (sellerId).
        if (existing.status() != AuctionStatus.DRAFT) {
            throw new ResourceConflictException("Solo se pueden eliminar subastas en estado DRAFT");
        }

        watchlistRepository.deleteByAuctionId(id);
        auctionRepository.deleteById(id);
    }

    public Auction getExistingAuction(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Subasta no encontrada con id: " + id));
    }

    public AuctionResponse toEnrichedResponse(Auction auction) {
        User seller = userService.getExistingUser(auction.sellerId());
        Category category = categoryService.getExistingCategory(auction.categoryId());
        String winnerUsername = auction.winnerId() != null
                ? userService.getExistingUser(auction.winnerId()).username()
                : null;
        int bidCount = bidRepository.findByAuctionId(auction.id()).size();
        BigDecimal minNextBid = calculateMinNextBid(auction, bidCount);

        return auctionMapper.toResponse(
                auction,
                minNextBid,
                seller.username(),
                category.name(),
                winnerUsername,
                bidCount
        );
    }

    /**
     * Calcula la puja mínima permitida:
     * - Si no hay pujas, es el precio de salida.
     * - Si ya hay pujas, es currentPrice + incremento mínimo (1% redondeado por escala, suelo 0.10 €).
     */
    public BigDecimal calculateMinNextBid(Auction auction, int bidCount) {
        if (bidCount == 0) {
            return auction.startingPrice();
        }
        return auction.currentPrice().add(calculateMinIncrement(auction.startingPrice()));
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
        // >= 10 €: redondeo a la decena de euro más cercana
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
