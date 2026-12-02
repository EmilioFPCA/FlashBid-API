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

        User saved = userRepository.save(userMapper.toNewModel(userRepository.nextId(), request));
        return userMapper.toResponse(saved);
    }

    public UserResponse update(Long id, UserRequest request) {
        User existing = getExistingUser(id);
        validateRequiredFields(request);

        userRepository.findByEmail(request.email())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Ya existe un usuario con el email: " + request.email());
                });

        userRepository.findByUsername(request.username())
                .filter(other -> !other.id().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Ya existe un usuario con el username: " + request.username());
                });

        String passwordHash = (request.password() == null || request.password().isBlank())
                ? existing.passwordHash()
                : request.password(); // TODO: Hashear password con BCrypt.

        User updated = new User(
                existing.id(),
                request.username(),
                request.email(),
                passwordHash,
                existing.role(),
                request.bio(),
                request.avatarUrl(),
                existing.active(),
                existing.createdAt()
        );
        return userMapper.toResponse(userRepository.save(updated));
    }

    public UserResponse updateStatus(Long id, boolean active) {
        // TODO: Restringir esta operación a rol ADMIN cuando tengamos JWT.
        User existing = getExistingUser(id);
        User updated = new User(
                existing.id(),
                existing.username(),
                existing.email(),
                existing.passwordHash(),
                existing.role(),
                existing.bio(),
                existing.avatarUrl(),
                active,
                existing.createdAt()
        );
        return userMapper.toResponse(userRepository.save(updated));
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
