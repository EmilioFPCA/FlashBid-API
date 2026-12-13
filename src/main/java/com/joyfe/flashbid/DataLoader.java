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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Component
public class DataLoader implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final WatchlistRepository watchlistRepository;
    private final PasswordEncoder passwordEncoder;

    public DataLoader(
            UserRepository userRepository,
            CategoryRepository categoryRepository,
            AuctionRepository auctionRepository,
            BidRepository bidRepository,
            WatchlistRepository watchlistRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.watchlistRepository = watchlistRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        ensureExtraCategories();

        if (userRepository.count() == 0) {
            seedInitialData();
        } else {
            ensurePasswordsEncoded();
            ensureMinimumSampleAuctions();
        }
    }

    private void seedInitialData() {
        LocalDateTime now = LocalDateTime.now();

        // 1. Usuarios (6 usuarios; nuevo_user sin subastas ni pujas para probar DELETE 204)
        User admin = saveUserWithBalance(new User(
                "admin", "admin@flashbid.es", "admin123",
                UserRole.ADMIN, "Administrador de FlashBid", null, true, now.minusDays(30)), "2500.00");

        User andres = saveUserWithBalance(new User(
                "andres_dev", "andres@flashbid.es", "1234",
                UserRole.USER, "Coleccionista de sneakers y tech", null, true, now.minusDays(15)), "1000.00");

        User marta = saveUserWithBalance(new User(
                "dev_marta", "marta@flashbid.es", "1234",
                UserRole.USER, "Amante de los teclados mecánicos", null, true, now.minusDays(10)), "1000.00");

        User luis = saveUserWithBalance(new User(
                "analog_luis", "luis@flashbid.es", "1234",
                UserRole.USER, "Fotografía analógica y retro", null, true, now.minusDays(7)), "1000.00");

        User sofia = saveUserWithBalance(new User(
                "sofia_vintage", "sofia@flashbid.es", "1234",
                UserRole.USER, "Relojes, vinilos y diseño", null, true, now.minusDays(5)), "800.00");

        saveUserWithBalance(new User(
                "nuevo_user", "nuevo@flashbid.es", "1234",
                UserRole.USER, "Recién llegado", null, true, now.minusDays(1)), "500.00");

        // 2. Categorías
        Category sneakers = findCat("Sneakers");
        Category tech = findCat("Tecnología");
        Category photo = findCat("Fotografía");
        Category collectibles = findCat("Coleccionismo");
        Category gaming = findCat("Gaming");
        Category audio = findCat("Audio & Hi-Fi");
        Category watches = findCat("Relojes");
        Category retro = findCat("Consolas Retro");

        // 3. Subastas (10 subastas de ejemplo: ACTIVE, DRAFT, SCHEDULED y ENDED)
        Auction jordan = saveAuctionWithSecondaries(new Auction(
                "Air Jordan 1 Retro High OG",
                "Talla EU 43 • Caja original precintada",
                "Zapatillas nuevas sin estrenar, comprobadas y con factura.",
                "https://images.unsplash.com/photo-1552346154-21d32810aba3?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("200.00"), new BigDecimal("204.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(3), now.plusMinutes(7),
                andres.getId(), sneakers.getId(), marta.getId(), now.minusHours(1)),
                Set.of(collectibles.getId()));

        Auction keychron = saveAuctionWithSecondaries(new Auction(
                "Teclado Mecánico Keychron Q1 Pro",
                "Switches Brown • Layout ISO Español",
                "Teclado aluminio CNC inalámbrico en estado impecable.",
                "https://images.unsplash.com/photo-1595225476474-87563907a212?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("80.00"), new BigDecimal("82.00"), 900,
                AuctionStatus.ACTIVE, now.minusMinutes(2), now.plusMinutes(13),
                marta.getId(), tech.getId(), luis.getId(), now.minusHours(2)),
                Set.of(gaming.getId()));

        Auction sony = saveAuctionWithSecondaries(new Auction(
                "Auriculares Sony WH-1000XM5",
                "Cancelación activa • Color negro • Precintados",
                "Auriculares inalámbricos tope de gama con funda rígida original.",
                "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("160.00"), new BigDecimal("165.00"), 900,
                AuctionStatus.ACTIVE, now.minusMinutes(4), now.plusMinutes(11),
                luis.getId(), audio.getId(), andres.getId(), now.minusMinutes(40)),
                Set.of(tech.getId()));

        Auction n64 = saveAuctionWithSecondaries(new Auction(
                "Nintendo 64 Edición Pikachu",
                "Consola original + mando amarillo • Probada",
                "Edición especial europea con cables originales y Expansion Pak.",
                "https://images.unsplash.com/photo-1550745165-9bc0b252726f?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("110.00"), new BigDecimal("110.00"), 720,
                AuctionStatus.ACTIVE, now.minusMinutes(1), now.plusMinutes(11),
                sofia.getId(), retro.getId(), null, now.minusMinutes(25)),
                Set.of(gaming.getId(), collectibles.getId()));

        Auction logitech = saveAuctionWithSecondaries(new Auction(
                "Ratón Logitech G Pro X Superlight",
                "Blanco • 63g • Sensor HERO 25K",
                "Usado 2 semanas, incluye receptor Lightspeed y grips sin estrenar.",
                "https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("55.00"), new BigDecimal("58.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(5), now.plusMinutes(5),
                marta.getId(), gaming.getId(), sofia.getId(), now.minusMinutes(50)),
                Set.of(tech.getId()));

        Auction daftPunk = saveAuctionWithSecondaries(new Auction(
                "Vinilo Daft Punk — Random Access Memories",
                "Doble LP 180g • Edición 10º Aniversario",
                "Precintado de fábrica, portada gatefold sin marcas.",
                "https://images.unsplash.com/photo-1603048588665-791ca8aea617?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("25.00"), new BigDecimal("25.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(1), now.plusMinutes(9),
                sofia.getId(), collectibles.getId(), null, now.minusMinutes(15)),
                Set.of(audio.getId()));

        Auction canon = saveAuctionWithSecondaries(new Auction(
                "Cámara Analógica Canon AE-1",
                "Objetivo 50mm f/1.8 • Revisada",
                "Fotómetro funcionando al 100%, incluye correa original.",
                "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("90.00"), new BigDecimal("90.00"), 900,
                AuctionStatus.SCHEDULED, now.plusHours(2), now.plusHours(2).plusMinutes(15),
                luis.getId(), photo.getId(), null, now.minusHours(1)),
                Set.of(collectibles.getId()));

        saveAuctionWithSecondaries(new Auction(
                "iPad Air M1 64GB",
                "Gris espacial • Funda magnética incluida",
                "Borrador listo para publicar con batería al 96%.",
                "https://images.unsplash.com/photo-1544244015-0df4b3ffc6b0?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("320.00"), new BigDecimal("320.00"), 900,
                AuctionStatus.DRAFT, null, null,
                andres.getId(), tech.getId(), null, now.minusMinutes(30)),
                Set.of());

        saveAuctionWithSecondaries(new Auction(
                "Nike Dunk Low Panda DS",
                "Talla EU 42 • Deadstock original",
                "Borrador de prueba listo para editar o eliminar.",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("95.00"), new BigDecimal("95.00"), 600,
                AuctionStatus.DRAFT, null, null,
                marta.getId(), sneakers.getId(), null, now.minusMinutes(20)),
                Set.of());

        Auction casio = saveAuctionWithSecondaries(new Auction(
                "Casio G-Shock Edición Limitada",
                "Resina mate • Caja metálica original",
                "Subasta cerrada con éxito en el último minuto.",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("85.00"), new BigDecimal("115.00"), 600,
                AuctionStatus.ENDED, now.minusDays(1).minusMinutes(10), now.minusDays(1),
                sofia.getId(), watches.getId(), andres.getId(), now.minusDays(1).minusHours(1)),
                Set.of(collectibles.getId()));

        // 4. Pujas iniciales
        bidRepository.save(new Bid(new BigDecimal("200.00"), jordan.getId(), luis.getId(), now.minusMinutes(2)));
        bidRepository.save(new Bid(new BigDecimal("204.00"), jordan.getId(), marta.getId(), now.minusMinutes(1)));
        bidRepository.save(new Bid(new BigDecimal("82.00"), keychron.getId(), luis.getId(), now.minusMinutes(1)));
        bidRepository.save(new Bid(new BigDecimal("165.00"), sony.getId(), andres.getId(), now.minusMinutes(2)));
        bidRepository.save(new Bid(new BigDecimal("58.00"), logitech.getId(), sofia.getId(), now.minusMinutes(3)));
        bidRepository.save(new Bid(new BigDecimal("115.00"), casio.getId(), andres.getId(), now.minusDays(1).minusMinutes(1)));

        // Ajustar saldo retenido coherente con las pujas activas iniciales
        marta.setBalance(marta.getBalance().subtract(new BigDecimal("204.00")));
        marta.setReservedBalance(new BigDecimal("204.00"));
        userRepository.save(marta);

        luis.setBalance(luis.getBalance().subtract(new BigDecimal("82.00")));
        luis.setReservedBalance(new BigDecimal("82.00"));
        userRepository.save(luis);

        andres.setBalance(andres.getBalance().subtract(new BigDecimal("165.00")));
        andres.setReservedBalance(new BigDecimal("165.00"));
        userRepository.save(andres);

        sofia.setBalance(sofia.getBalance().subtract(new BigDecimal("58.00")));
        sofia.setReservedBalance(new BigDecimal("58.00"));
        userRepository.save(sofia);

        // 5. Watchlist
        watchlistRepository.save(new WatchlistItem(andres.getId(), canon.getId(), now.minusMinutes(10)));
        watchlistRepository.save(new WatchlistItem(andres.getId(), n64.getId(), now.minusMinutes(6)));
        watchlistRepository.save(new WatchlistItem(admin.getId(), jordan.getId(), now.minusMinutes(5)));
    }

    /**
     * Si la base de datos SQLite ya existía con menos de 8 subastas, añade subastas extra de muestra
     * y asegura que los usuarios existentes tengan saldo inicial si están a 0.
     */
    private void ensureMinimumSampleAuctions() {
        List<User> users = userRepository.findAll();
        for (User u : users) {
            if (u.getBalance().compareTo(BigDecimal.ZERO) == 0
                    && u.getReservedBalance().compareTo(BigDecimal.ZERO) == 0) {
                u.setBalance(new BigDecimal("1000.00"));
                userRepository.save(u);
            }
        }

        if (auctionRepository.count() >= 8 || users.isEmpty()) {
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        Long sellerA = users.get(0).getId();
        Long sellerB = users.size() > 1 ? users.get(1).getId() : sellerA;
        Long sellerC = users.size() > 2 ? users.get(2).getId() : sellerA;

        Category tech = findCat("Tecnología");
        Category gaming = findCat("Gaming");
        Category audio = findCat("Audio & Hi-Fi");
        Category retro = findCat("Consolas Retro");
        Category collectibles = findCat("Coleccionismo");
        Category watches = findCat("Relojes");

        saveAuctionWithSecondaries(new Auction(
                "Nintendo 64 Edición Pikachu",
                "Consola original + mando amarillo • Probada",
                "Edición especial europea con cables originales y Expansion Pak.",
                "https://images.unsplash.com/photo-1550745165-9bc0b252726f?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("110.00"), new BigDecimal("110.00"), 720,
                AuctionStatus.ACTIVE, now.minusMinutes(1), now.plusMinutes(11),
                sellerA, retro.getId(), null, now.minusMinutes(25)),
                Set.of(gaming.getId(), collectibles.getId()));

        saveAuctionWithSecondaries(new Auction(
                "Auriculares Sony WH-1000XM5",
                "Cancelación activa • Color negro • Precintados",
                "Auriculares inalámbricos tope de gama con funda rígida original.",
                "https://images.unsplash.com/photo-1546435770-a3e426bf472b?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("160.00"), new BigDecimal("160.00"), 900,
                AuctionStatus.ACTIVE, now.minusMinutes(2), now.plusMinutes(13),
                sellerB, audio.getId(), null, now.minusMinutes(20)),
                Set.of(tech.getId()));

        saveAuctionWithSecondaries(new Auction(
                "Ratón Logitech G Pro X Superlight",
                "Blanco • 63g • Sensor HERO 25K",
                "Usado 2 semanas, incluye receptor Lightspeed y grips sin estrenar.",
                "https://images.unsplash.com/photo-1527864550417-7fd91fc51a46?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("55.00"), new BigDecimal("55.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(2), now.plusMinutes(8),
                sellerC, gaming.getId(), null, now.minusMinutes(18)),
                Set.of(tech.getId()));

        saveAuctionWithSecondaries(new Auction(
                "Vinilo Daft Punk — Random Access Memories",
                "Doble LP 180g • Edición 10º Aniversario",
                "Precintado de fábrica, portada gatefold sin marcas.",
                "https://images.unsplash.com/photo-1603048588665-791ca8aea617?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("25.00"), new BigDecimal("25.00"), 600,
                AuctionStatus.ACTIVE, now.minusMinutes(1), now.plusMinutes(9),
                sellerB, collectibles.getId(), null, now.minusMinutes(15)),
                Set.of(audio.getId()));

        saveAuctionWithSecondaries(new Auction(
                "Casio G-Shock Edición Limitada",
                "Resina mate • Caja metálica original",
                "Subasta cerrada con éxito en el último minuto.",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?auto=format&fit=crop&w=800&q=80",
                new BigDecimal("85.00"), new BigDecimal("115.00"), 600,
                AuctionStatus.ENDED, now.minusDays(1).minusMinutes(10), now.minusDays(1),
                sellerA, watches.getId(), sellerB, now.minusDays(1).minusHours(1)),
                Set.of(collectibles.getId()));
    }

    private User saveUserWithBalance(User user, String balance) {
        if (user.getPasswordHash() != null && !isBcryptHash(user.getPasswordHash())) {
            user.setPasswordHash(passwordEncoder.encode(user.getPasswordHash()));
        }
        user.setBalance(new BigDecimal(balance));
        return userRepository.save(user);
    }

    private void ensurePasswordsEncoded() {
        for (User user : userRepository.findAll()) {
            String raw = user.getPasswordHash();
            if (raw != null && !raw.isBlank() && !isBcryptHash(raw)) {
                user.setPasswordHash(passwordEncoder.encode(raw));
                userRepository.save(user);
            }
        }
    }

    private boolean isBcryptHash(String value) {
        return value.startsWith("$2a$") || value.startsWith("$2b$") || value.startsWith("$2y$");
    }

    private Auction saveAuctionWithSecondaries(Auction auction, Set<Long> secondaryIds) {
        auction.setSecondaryCategoryIds(secondaryIds);
        return auctionRepository.save(auction);
    }

    private Category findCat(String name) {
        return categoryRepository.findByNameIgnoreCase(name).orElseThrow();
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
                new Category("Hogar & Diseño", "Lámparas, café de especialidad y decoración"),
                new Category("Móviles & Tablets", "Smartphones, tablets y accesorios"),
                new Category("Informática", "Portátiles, componentes PC y tarjetas gráficas"),
                new Category("Cartas TCG", "Pokémon, Magic, Yu-Gi-Oh! y cajas selladas"),
                new Category("LEGO & Maquetas", "Sets descatalogados, maquetas y modelismo"),
                new Category("Joyería & Lujo", "Anillos, collares, bolsos y accesorios premium"),
                new Category("Vinilos & Música", "LPs de colección, cassettes y ediciones especiales"),
                new Category("Motor & Ciclismo", "Cascos, accesorios de moto, bicis y componentes"),
                new Category("Libros & Cine", "Primeras ediciones, steelbooks y coleccionables"),
                new Category("Juegos de Mesa", "Ediciones Kickstarter, rol y juegos modernos"),
                new Category("Cocina & Café", "Cafeteras espresso, cuchillos y gadgets culinarios"),
                new Category("Outdoor & Camping", "Mochilas técnicas, senderismo y aventura"),
                new Category("Bricolaje & Herramientas", "Herramientas eléctricas, precisión y taller"),
                new Category("Perfumes & Belleza", "Fragancias nicho y sets de cuidado personal"),
                new Category("Antigüedades", "Objetos vintage, cerámica y piezas históricas"),
                new Category("Mascotas", "Accesorios y gadgets para perros y gatos"),
                new Category("Viajes & Maletas", "Maletas rígidas, mochilas de cabina y accesorios")
        );

        for (Category cat : defaults) {
            if (categoryRepository.findByNameIgnoreCase(cat.getName()).isEmpty()) {
                categoryRepository.save(cat);
            }
        }
    }
}
