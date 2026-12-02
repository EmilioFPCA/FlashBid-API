package com.joyfe.flashbid;

import com.joyfe.flashbid.model.Auction;
import com.joyfe.flashbid.model.AuctionStatus;
import com.joyfe.flashbid.model.Bid;
import com.joyfe.flashbid.model.Category;
import com.joyfe.flashbid.model.User;
import com.joyfe.flashbid.model.UserRole;
import com.joyfe.flashbid.model.WatchlistItem;
import com.joyfe.flashbid.repository.AuctionRepository;
import com.joyfe.flashbid.repository.BidRepository;
import com.joyfe.flashbid.repository.CategoryRepository;
import com.joyfe.flashbid.repository.UserRepository;
import com.joyfe.flashbid.repository.WatchlistRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Component
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final WatchlistRepository watchlistRepository;

    public DataLoader(
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            WatchlistRepository watchlistRepository
    ) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Usuarios
        User admin = userRepository.save(new User(
                userRepository.nextId(), "admin", "admin@flashbid.es", "admin123",
                UserRole.ADMIN, "Administrador de FlashBid", null, true, now.minusDays(30)));

        User andres = userRepository.save(new User(
                userRepository.nextId(), "andres_dev", "andres@flashbid.es", "1234",
                UserRole.USER, "Coleccionista de sneakers y tech", null, true, now.minusDays(15)));

        User marta = userRepository.save(new User(
                userRepository.nextId(), "dev_marta", "marta@flashbid.es", "1234",
                UserRole.USER, "Amante de los teclados mecánicos", null, true, now.minusDays(10)));

        User luis = userRepository.save(new User(
                userRepository.nextId(), "analog_luis", "luis@flashbid.es", "1234",
                UserRole.USER, "Fotografía analógica", null, true, now.minusDays(7)));

        // Usuario sin actividad (útil para probar DELETE 204)
        userRepository.save(new User(
                userRepository.nextId(), "nuevo_user", "nuevo@flashbid.es", "1234",
                UserRole.USER, "Recién llegado", null, true, now.minusDays(1)));

        // 2. Categorías
        Category sneakers = categoryRepository.save(new Category(
                categoryRepository.nextId(), "Sneakers", "Zapatillas de edición limitada"));
        Category tech = categoryRepository.save(new Category(
                categoryRepository.nextId(), "Tecnología", "Periféricos, audio y gadgets"));
        Category photo = categoryRepository.save(new Category(
                categoryRepository.nextId(), "Fotografía", "Cámaras y objetivos"));
        // Categoría vacía (útil para probar DELETE 204)
        categoryRepository.save(new Category(
                categoryRepository.nextId(), "Coleccionismo", "Vinilos, cartas y piezas únicas"));

        // 3. Subastas
        Auction jordan = auctionRepository.save(new Auction(
                auctionRepository.nextId(),
                "Air Jordan 1 Retro High OG",
                "Talla EU 43 • Caja original precintada",
                "Zapatillas nuevas sin estrenar, comprobadas.",
                "https://images.unsplash.com/photo-1552346154-21d32810aba3?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("200.00"), new BigDecimal("204.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(3), now.plusMinutes(7),
                andres.id(), sneakers.id(), marta.id(), now.minusHours(1)));

        Auction keychron = auctionRepository.save(new Auction(
                auctionRepository.nextId(),
                "Teclado Mecánico Keychron Q1 Pro",
                "Switches Brown • Layout ISO Español",
                "Teclado aluminio CNC inalámbrico en estado impecable.",
                "https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("80.00"), new BigDecimal("82.00"), 900,
                AuctionStatus.ACTIVE, now.minusMinutes(2), now.plusMinutes(13),
                marta.id(), tech.id(), luis.id(), now.minusHours(2)));

        Auction canon = auctionRepository.save(new Auction(
                auctionRepository.nextId(),
                "Cámara Analógica Canon AE-1",
                "Objetivo 50mm f/1.8 • Revisada",
                "Fotómetro funcionando al 100%, incluye correa original.",
                "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("90.00"), new BigDecimal("90.00"), 900,
                AuctionStatus.SCHEDULED, now.plusHours(2), now.plusHours(2).plusMinutes(15),
                luis.id(), photo.id(), null, now.minusHours(1)));

        // Borrador (DRAFT, privado del vendedor)
        auctionRepository.save(new Auction(
                auctionRepository.nextId(),
                "iPad Air M1 64GB",
                "Gris espacial • Funda incluida",
                "Borrador listo para publicar.",
                "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("320.00"), new BigDecimal("320.00"), 900,
                AuctionStatus.DRAFT, null, null,
                andres.id(), tech.id(), null, now.minusMinutes(30)));

        // 4. Pujas
        bidRepository.save(new Bid(
                bidRepository.nextId(), new BigDecimal("200.00"), jordan.id(), luis.id(), now.minusMinutes(2)));
        bidRepository.save(new Bid(
                bidRepository.nextId(), new BigDecimal("204.00"), jordan.id(), marta.id(), now.minusMinutes(1)));
        bidRepository.save(new Bid(
                bidRepository.nextId(), new BigDecimal("82.00"), keychron.id(), luis.id(), now.minusMinutes(1)));

        // 5. Watchlist
        watchlistRepository.save(new WatchlistItem(
                watchlistRepository.nextId(), andres.id(), canon.id(), now.minusMinutes(10)));
        watchlistRepository.save(new WatchlistItem(
                watchlistRepository.nextId(), admin.id(), jordan.id(), now.minusMinutes(5)));
    }
}
