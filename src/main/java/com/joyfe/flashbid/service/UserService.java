package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.UserRequest;
import com.joyfe.flashbid.dto.UserResponse;
import com.joyfe.flashbid.dto.WalletUpdateEvent;
import com.joyfe.flashbid.exception.DuplicateResourceException;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.UserMapper;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.BidRepository;
import com.joyfe.flashbid.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final UserMapper userMapper;
    private final AuctionEventPublisher eventPublisher;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            UserMapper userMapper,
            AuctionEventPublisher eventPublisher,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.userMapper = userMapper;
        this.eventPublisher = eventPublisher;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
    }

    public Page<UserResponse> findAllPaged(Pageable pageable) {
        List<UserResponse> all = findAll();
        int start = (int) Math.min(pageable.getOffset(), all.size());
        int end = Math.min(start + pageable.getPageSize(), all.size());
        return new PageImpl<>(all.subList(start, end), pageable, all.size());
    }

    public UserResponse findById(Long id) {
        return userMapper.toResponse(getExistingUser(id));
    }

    public UserResponse create(UserRequest request) {
        validateRequiredFields(request);

        if (userRepository.findByEmail(request.email()).isPresent()) {
            throw new DuplicateResourceException("Ya existe un usuario con el email: " + request.email());
        }
        if (userRepository.findByUsername(request.username()).isPresent()) {
            throw new DuplicateResourceException("Ya existe un usuario con el username: " + request.username());
        }

        User newUser = userMapper.toNewModel(request);
        if (request.password() != null && !request.password().isBlank()) {
            newUser.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        User saved = userRepository.save(newUser);
        return userMapper.toResponse(saved);
    }

    public UserResponse update(Long id, UserRequest request) {
        User existing = getExistingUser(id);
        validateRequiredFields(request);

        userRepository.findByEmail(request.email())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Ya existe un usuario con el email: " + request.email());
                });

        userRepository.findByUsername(request.username())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Ya existe un usuario con el username: " + request.username());
                });

        existing.setUsername(request.username());
        existing.setEmail(request.email());
        if (request.password() != null && !request.password().isBlank()) {
            existing.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        existing.setBio(request.bio());
        existing.setAvatarUrl(request.avatarUrl());

        return userMapper.toResponse(userRepository.save(existing));
    }

    public UserResponse updateStatus(Long id, boolean active) {
        // TODO: Restringir esta operación a rol ADMIN cuando tengamos JWT.
        User existing = getExistingUser(id);
        existing.setActive(active);
        return userMapper.toResponse(userRepository.save(existing));
    }

    public UserResponse deposit(Long id, BigDecimal amount) {
        validatePositiveAmount(amount);
        User existing = getExistingUser(id);
        existing.setBalance(existing.getBalance().add(amount));
        User saved = userRepository.save(existing);
        emitWallet(saved, "DEPOSIT");
        return userMapper.toResponse(saved);
    }

    public UserResponse withdraw(Long id, BigDecimal amount) {
        validatePositiveAmount(amount);
        User existing = getExistingUser(id);
        if (existing.getBalance().compareTo(amount) < 0) {
            throw new InvalidOperationException("Saldo insuficiente para retirar " + amount + " €");
        }
        existing.setBalance(existing.getBalance().subtract(amount));
        User saved = userRepository.save(existing);
        emitWallet(saved, "WITHDRAW");
        return userMapper.toResponse(saved);
    }

    /**
     * Retiene saldo disponible del pujador (balance -> reservedBalance).
     */
    public void reserveForBid(User bidder, BigDecimal amountToReserve) {
        if (amountToReserve.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        if (bidder.getBalance().compareTo(amountToReserve) < 0) {
            throw new InvalidOperationException(
                    "Saldo insuficiente. Necesitas " + amountToReserve + " € disponibles (saldo actual: " + bidder.getBalance() + " €)"
            );
        }
        bidder.setBalance(bidder.getBalance().subtract(amountToReserve));
        bidder.setReservedBalance(bidder.getReservedBalance().add(amountToReserve));
        User saved = userRepository.save(bidder);
        emitWallet(saved, "BID_RESERVED");
    }

    /**
     * Devuelve el saldo retenido al postor que ha sido superado (reservedBalance -> balance).
     */
    public void refundOutbidLeader(Long previousLeaderId, BigDecimal amountToRefund) {
        if (previousLeaderId == null || amountToRefund == null || amountToRefund.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        User previousLeader = getExistingUser(previousLeaderId);
        BigDecimal nextReserved = previousLeader.getReservedBalance().subtract(amountToRefund).max(BigDecimal.ZERO);
        previousLeader.setReservedBalance(nextReserved);
        previousLeader.setBalance(previousLeader.getBalance().add(amountToRefund));
        User saved = userRepository.save(previousLeader);
        emitWallet(saved, "OUTBID_REFUND");
    }

    /**
     * Liquida una subasta finalizada con ganador: descuenta del saldo retenido del ganador y acredita al vendedor.
     */
    public void settleAuctionWin(Long winnerId, Long sellerId, BigDecimal finalPrice) {
        if (winnerId == null || sellerId == null || finalPrice == null || finalPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }
        User winner = getExistingUser(winnerId);
        BigDecimal nextReserved = winner.getReservedBalance().subtract(finalPrice).max(BigDecimal.ZERO);
        winner.setReservedBalance(nextReserved);
        emitWallet(userRepository.save(winner), "AUCTION_WON");

        User seller = getExistingUser(sellerId);
        seller.setBalance(seller.getBalance().add(finalPrice));
        emitWallet(userRepository.save(seller), "AUCTION_SOLD");
    }

    private void emitWallet(User user, String reason) {
        eventPublisher.publishWalletUpdate(new WalletUpdateEvent(
                user.getId(),
                user.getBalance(),
                user.getReservedBalance(),
                reason
        ));
    }

    private void validatePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidOperationException("El importe debe ser mayor que 0 €");
        }
    }

    public void delete(Long id) {
        getExistingUser(id);

        if (!auctionRepository.findBySellerId(id).isEmpty() || !bidRepository.findByBidderId(id).isEmpty()) {
            throw new ResourceConflictException(
                    "No se puede eliminar el usuario porque tiene subastas o pujas asociadas; desactívalo en su lugar."
            );
        }

        userRepository.deleteById(id);
    }

    public User getExistingUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado con id: " + id));
    }

    private void validateRequiredFields(UserRequest request) {
        if (request.username() == null || request.username().isBlank()) {
            throw new InvalidOperationException("El nombre de usuario es obligatorio");
        }
        if (request.email() == null || request.email().isBlank()) {
            throw new InvalidOperationException("El email es obligatorio");
        }
    }
}
