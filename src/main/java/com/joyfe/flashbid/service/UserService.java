package com.joyfe.flashbid.service;

import com.joyfe.flashbid.dto.UserRequest;
import com.joyfe.flashbid.dto.UserResponse;
import com.joyfe.flashbid.exception.DuplicateResourceException;
import com.joyfe.flashbid.exception.InvalidOperationException;
import com.joyfe.flashbid.exception.ResourceConflictException;
import com.joyfe.flashbid.exception.ResourceNotFoundException;
import com.joyfe.flashbid.mapper.UserMapper;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.BidRepository;
import com.joyfe.flashbid.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final UserMapper userMapper;

    public UserService(
            UserRepository userRepository,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            UserMapper userMapper
    ) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.userMapper = userMapper;
    }

    // TODO: Añadir paginación con Pageable.
    public List<UserResponse> findAll() {
        return userRepository.findAll().stream()
                .map(userMapper::toResponse)
                .toList();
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

        User saved = userRepository.save(userMapper.toNewModel(request));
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
            existing.setPasswordHash(request.password()); // TODO: Hashear password con BCrypt.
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
        return userMapper.toResponse(userRepository.save(existing));
    }

    public UserResponse withdraw(Long id, BigDecimal amount) {
        validatePositiveAmount(amount);
        User existing = getExistingUser(id);
        if (existing.getBalance().compareTo(amount) < 0) {
            throw new InvalidOperationException("Saldo insuficiente para retirar " + amount + " €");
        }
        existing.setBalance(existing.getBalance().subtract(amount));
        return userMapper.toResponse(userRepository.save(existing));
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
