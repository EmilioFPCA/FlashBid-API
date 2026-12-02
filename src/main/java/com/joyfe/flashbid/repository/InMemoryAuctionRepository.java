package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryAuctionRepository implements AuctionRepository {

    private final Map<Long, Auction> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public Auction save(Auction item) {
        storage.put(item.id(), item);
        return item;
    }

    @Override
    public Optional<Auction> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Auction> findAll() {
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
    public List<Auction> findBySellerId(Long sellerId) {
        return storage.values().stream()
                .filter(a -> a.sellerId().equals(sellerId))
                .toList();
    }

    @Override
    public List<Auction> findByCategoryId(Long categoryId) {
        return storage.values().stream()
                .filter(a -> a.categoryId().equals(categoryId))
                .toList();
    }

    @Override
    public List<Auction> findByStatus(AuctionStatus status) {
        return storage.values().stream()
                .filter(a -> a.status() == status)
                .toList();
    }
}
