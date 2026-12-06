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
import java.util.List;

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
        ensureExtraCategories();

        if (userRepository.count() > 0) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();

        // 1. Usuarios
        User admin = userRepository.save(new User(
                "admin", "admin@flashbid.es", "admin123",
                UserRole.ADMIN, "Administrador de FlashBid", null, true, now.minusDays(30)));

        User andres = userRepository.save(new User(
                "andres_dev", "andres@flashbid.es", "1234",
                UserRole.USER, "Coleccionista de sneakers y tech", null, true, now.minusDays(15)));

        User marta = userRepository.save(new User(
                "dev_marta", "marta@flashbid.es", "1234",
                UserRole.USER, "Amante de los teclados mecánicos", null, true, now.minusDays(10)));

        User luis = userRepository.save(new User(
                "analog_luis", "luis@flashbid.es", "1234",
                UserRole.USER, "Fotografía analógica", null, true, now.minusDays(7)));

        userRepository.save(new User(
                "nuevo_user", "nuevo@flashbid.es", "1234",
                UserRole.USER, "Recién llegado", null, true, now.minusDays(1)));

        // 2. Categorías (ya aseguradas en ensureExtraCategories)
        Category sneakers = categoryRepository.findByNameIgnoreCase("Sneakers").orElseThrow();
        Category tech = categoryRepository.findByNameIgnoreCase("Tecnología").orElseThrow();
        Category photo = categoryRepository.findByNameIgnoreCase("Fotografía").orElseThrow();

        // 3. Subastas
        Auction jordan = auctionRepository.save(new Auction(
                "Air Jordan 1 Retro High OG",
                "Talla EU 43 • Caja original precintada",
                "Zapatillas nuevas sin estrenar, comprobadas.",
                "https://images.unsplash.com/photo-1552346154-21d32810aba3?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("200.00"), new BigDecimal("204.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(3), now.plusMinutes(7),
                andres.getId(), sneakers.getId(), marta.getId(), now.minusHours(1)));

        Auction keychron = auctionRepository.save(new Auction(
                "Teclado Mecánico Keychron Q1 Pro",
                "Switches Brown • Layout ISO Español",
                "Teclado aluminio CNC inalámbrico en estado impecable.",
                "https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("80.00"), new BigDecimal("82.00"), 900,
                AuctionStatus.ACTIVE, now.minusMinutes(2), now.plusMinutes(13),
                marta.getId(), tech.getId(), luis.getId(), now.minusHours(2)));

        Auction canon = auctionRepository.save(new Auction(
                "Cámara Analógica Canon AE-1",
                "Objetivo 50mm f/1.8 • Revisada",
                "Fotómetro funcionando al 100%, incluye correa original.",
                "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("90.00"), new BigDecimal("90.00"), 900,
                AuctionStatus.SCHEDULED, now.plusHours(2), now.plusHours(2).plusMinutes(15),
                luis.getId(), photo.getId(), null, now.minusHours(1)));

        auctionRepository.save(new Auction(
                "iPad Air M1 64GB",
                "Gris espacial • Funda incluida",
                "Borrador listo para publicar.",
                "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("320.00"), new BigDecimal("320.00"), 900,
                AuctionStatus.DRAFT, null, null,
                andres.getId(), tech.getId(), null, now.minusMinutes(30)));

        // 4. Pujas
        bidRepository.save(new Bid(
                new BigDecimal("200.00"), jordan.getId(), luis.getId(), now.minusMinutes(2)));
        bidRepository.save(new Bid(
                new BigDecimal("204.00"), jordan.getId(), marta.getId(), now.minusMinutes(1)));
        bidRepository.save(new Bid(
                new BigDecimal("82.00"), keychron.getId(), luis.getId(), now.minusMinutes(1)));

        // 5. Watchlist
        watchlistRepository.save(new WatchlistItem(
                andres.getId(), canon.getId(), now.minusMinutes(10)));
        watchlistRepository.save(new WatchlistItem(
                admin.getId(), jordan.getId(), now.minusMinutes(5)));
    }

    private void ensureExtraCategories() {
        List<Category> defaults = List.of(
                new Category("Sneakers", "Zapatillas de edición limitada"),
                new Category("Tecnología", "Periféricos, audio y gadgets"),
                new Category("Fotografía", "Cámaras y objetivos"),
                new Category("Coleccionismo", "Vinilos, cartas y piezas únicas"),
                new Category("Gaming", "Ratones, monitores y periféricos gaming"),
                new Category("Audio & Hi-Fi", "Auriculares, altavoces y DACs"),
                new Category("Relojes", "Relojes mecánicos, vintage y smartwatches"),
                new Category("Moda Streetwear", "Sudaderas, gorras y ediciones limitadas"),
                new Category("Consolas Retro", "Consolas clásicas y cartuchos"),
                new Category("Arte & Láminas", "Láminas numeradas y arte urbano"),
                new Category("Cómics & Manga", "Primeras ediciones y tomos especiales"),
                new Category("Instrumentos", "Pedales, sintetizadores y guitarras"),
                new Category("Deporte", "Material deportivo y ciclismo"),
                new Category("Hogar & Diseño", "Lámparas, café de especialidad y decoración")
        );

        for (Category cat : defaults) {
            if (categoryRepository.findByNameIgnoreCase(cat.getName()).isEmpty()) {
                categoryRepository.save(cat);
            }
        }
    }
}
