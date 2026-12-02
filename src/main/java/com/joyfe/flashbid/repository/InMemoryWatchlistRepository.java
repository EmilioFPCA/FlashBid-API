package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.WatchlistItem;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryWatchlistRepository implements WatchlistRepository {

    private final Map<Long, WatchlistItem> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public WatchlistItem save(WatchlistItem item) {
        storage.put(item.id(), item);
        return item;
    }

    @Override
    public Optional<WatchlistItem> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<WatchlistItem> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public boolean deleteById(Long id) {
        return storage.remove(id) != null;
    }

    @Override
    public int count() {
        return storage.size();
    }

    @Override
    public List<WatchlistItem> findByUserId(Long userId) {
        return storage.values().stream()
                .filter(w -> w.userId().equals(userId))
                .toList();
    }

    @Override
    public Optional<WatchlistItem> findByUserIdAndAuctionId(Long userId, Long auctionId) {
        return storage.values().stream()
                .filter(w -> w.userId().equals(userId) && w.auctionId().equals(auctionId))
                .findFirst();
    }

    @Override
    public void deleteByAuctionId(Long auctionId) {
        storage.values().removeIf(w -> w.auctionId().equals(auctionId));
    }
}
