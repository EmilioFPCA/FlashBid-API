package com.joyfe.flashbid.repository;

import com.joyfe.flashbid.model.Bid;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemoryBidRepository implements BidRepository {

    private final Map<Long, Bid> storage = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong(0);

    @Override
    public Long nextId() {
        return sequence.incrementAndGet();
    }

    @Override
    public Bid save(Bid item) {
        storage.put(item.id(), item);
        return item;
    }

    @Override
    public Optional<Bid> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Bid> findAll() {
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
    public List<Bid> findByAuctionId(Long auctionId) {
        return storage.values().stream()
                .filter(b -> b.auctionId().equals(auctionId))
                .toList();
    }

    @Override
    public List<Bid> findByBidderId(Long bidderId) {
        return storage.values().stream()
                .filter(b -> b.bidderId().equals(bidderId))
                .toList();
    }
}
