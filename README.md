# FlashBid API
Autor/a: Emilio · 2º DAW · DWES Proyecto 1

## Tema
API RESTful y WebSockets (STOMP) para **FlashBid**, una plataforma de **subastas flash en tiempo real** con salas de una duración máxima de 15 minutos.
Relaciona los recursos principales **Usuarios (`User`)** y **Categorías (`Category`)** con los recursos secundarios **Subastas (`Auction`)**, **Pujas (`Bid`)** y **Favoritos (`Watchlist`)**, incluyendo gestión de cartera (`balance` / `reservedBalance`), cierre automático programado y protección anti-sniping.

## Cómo arrancarla
`./mvnw spring-boot:run` (en PowerShell: `.\mvnw.cmd spring-boot:run`)  
La API queda disponible en `http://localhost:8080` y el endpoint WebSocket STOMP en `ws://localhost:8080/ws`.  
Los datos de ejemplo (6 usuarios con contraseñas cifradas en BCrypt, 30 categorías y 10+ subastas) se cargan automáticamente al arrancar mediante `DataLoader` sobre SQLite (`flashbid.db`).

## Endpoints

| Método | Ruta | Qué hace | Respuestas |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/auth/login` | Inicia sesión con email y contraseña | `200`, `400` |
| `POST` | `/api/v1/auth/register` | Registra una nueva cuenta de usuario | `201`, `400`, `409` |
| `GET` | `/api/v1/users` | Lista todos los usuarios | `200` |
| `GET` | `/api/v1/users/{id}` | Obtiene un usuario por ID | `200`, `404` |
| `POST` | `/api/v1/users` | Crea un usuario | `201` + `Location`, `400`, `409` |
| `PUT` | `/api/v1/users/{id}` | Actualiza los datos de un usuario | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/users/{id}/status` | Activa o desactiva una cuenta | `200`, `404` |
| `POST` | `/api/v1/users/{id}/deposit` | Ingresa saldo disponible en la cartera | `200`, `400`, `404` |
| `POST` | `/api/v1/users/{id}/withdraw` | Retira saldo disponible de la cartera | `200`, `400`, `404` |
| `DELETE` | `/api/v1/users/{id}` | Elimina un usuario sin subastas ni pujas | `204`, `404`, `409` |
| `GET` | `/api/v1/categories` | Lista todas las categorías | `200` |
| `GET` | `/api/v1/categories/{id}` | Obtiene una categoría por ID | `200`, `404` |
| `POST` | `/api/v1/categories` | Crea una categoría | `201` + `Location`, `400`, `409` |
| `PUT` | `/api/v1/categories/{id}` | Actualiza una categoría | `200`, `400`, `404`, `409` |
| `DELETE` | `/api/v1/categories/{id}` | Elimina una categoría sin subastas | `204`, `404`, `409` |
| `GET` | `/api/v1/auctions?status=&categoryId=&search=` | Lista subastas con filtros opcionales combinables | `200` |
| `GET` | `/api/v1/auctions/{id}` | Obtiene el detalle de una subasta | `200`, `404` |
| `GET` | `/api/v1/users/{userId}/auctions?status=` | Subastas creadas por un vendedor | `200`, `404` |
| `POST` | `/api/v1/auctions` | Crea una subasta en estado `DRAFT` (1 categoría principal + secundarias) | `201` + `Location`, `400`, `404` |
| `PUT` | `/api/v1/auctions/{id}` | Edita una subasta en estado `DRAFT` | `200`, `400`, `404`, `409` |
| `PATCH` | `/api/v1/auctions/{id}/publish` | Publica un borrador (`DRAFT` → `ACTIVE`) | `200`, `404`, `409` |
| `PATCH` | `/api/v1/auctions/{id}/cancel` | Cancela una subasta activa/programada y devuelve el saldo retenido (`ADMIN`) | `200`, `403`, `404`, `409` |
| `DELETE` | `/api/v1/auctions/{id}` | Elimina una subasta en estado `DRAFT` | `204`, `404`, `409` |
| `POST` | `/api/v1/uploads` | Sube una imagen (`multipart/form-data`, máx. 5 MB) y devuelve su URL en `/uploads/**` | `201` + `Location`, `400`, `401` |
| `GET` | `/api/v1/auctions/{auctionId}/bids` | Historial de pujas de una subasta | `200`, `404` |
| `GET` | `/api/v1/users/{userId}/bids` | Historial de pujas de un usuario | `200`, `404` |
| `GET` | `/api/v1/bids/{id}` | Obtiene una puja por ID | `200`, `404` |
| `POST` | `/api/v1/auctions/{auctionId}/bids` | Registra una puja (retiene saldo, devuelve al líder anterior, anti-sniping y emite WebSocket) | `201` + `Location`, `400`, `404`, `409` |
| `GET` | `/api/v1/users/{userId}/watchlist` | Lista de favoritos de un usuario | `200`, `404` |
| `POST` | `/api/v1/users/{userId}/watchlist/{auctionId}` | Añade una subasta a favoritos | `201`, `404`, `409` |
| `DELETE` | `/api/v1/users/{userId}/watchlist/{auctionId}` | Quita una subasta de favoritos | `204`, `404` |

### Canales WebSocket (STOMP en `ws://localhost:8080/ws`)
- `/topic/auctions` — Actualizaciones de precio, pujas, publicaciones y cierres para el catálogo.
- `/topic/auctions/{auctionId}` — Eventos en directo dentro de una sala concreta (`NEW_BID`, `AUCTION_PUBLISHED`, `AUCTION_ENDED`).
- `/topic/users/{userId}/wallet` — Actualizaciones en vivo de `balance` y `reservedBalance` al pujar, ser superado, ganar o vender.

## Reglas de negocio
- **404 (`ResourceNotFoundException`)** cuando se consulta, edita o borra un recurso inexistente o se referencia un `sellerId`/`categoryId`/`auctionId` que no existe.
- **409 (`DuplicateResourceException` / `ResourceConflictException`)** cuando:
  - Se intenta crear o editar un usuario con `email`/`username` duplicado o una categoría con nombre duplicado.
  - Se intenta eliminar un usuario con subastas/pujas o una categoría con subastas asociadas.
  - Se intenta editar, borrar o publicar una subasta que no está en `DRAFT`, o pujar en una subasta que no está `ACTIVE` o cuyo tiempo ya venció.
  - Se añade a Watchlist una subasta que ya estaba guardada.
- **400 (`InvalidOperationException`)** cuando:
  - El vendedor intenta pujar en su propia subasta.
  - El importe de la puja es menor al mínimo calculado (`1 %` redondeado por escala) o el usuario no tiene `balance` suficiente.
  - La duración de la subasta sale del rango permitido (`60` a `900` segundos) o el importe de depósito/retirada es `≤ 0` / superior al saldo disponible.

## Ampliaciones hechas
- **`PATCH` de estado:** `PATCH /api/v1/auctions/{id}/publish` y `PATCH /api/v1/users/{id}/status`.
- **`PUT` de recursos secundarios:** `PUT /api/v1/auctions/{id}` y `PUT /api/v1/categories/{id}`.
- **Filtros opcionales combinados:** `GET /api/v1/auctions?status=&categoryId=&search=` (combinables entre sí; `categoryId` busca tanto en la categoría principal como en secundarias).
- **Extras técnicos:** seguridad **Spring Security + JWT (HS256) + BCrypt** stateless, persistencia real con **Spring Data JPA + SQLite**, **WebSockets STOMP** en tiempo real, subida de imágenes `multipart/form-data`, cierre automático `@Scheduled`, sistema de cartera con saldo retenido (`escrow`) y CORS configurado para Vite.

## Decisiones
- **Arquitectura en capas estricta:** todos los controllers (`AuthController`, `UserController`, `CategoryController`, `AuctionController`, `BidController`, `WatchlistController`) delegan únicamente en sus servicios y nunca acceden directamente a repositorios ni devuelven entidades JPA.
- **Cartera con retención (`balance` + `reservedBalance`):** garantiza que cada puja tenga fondos reales, devuelve al instante el importe al postor superado y liquida automáticamente el pago al vendedor al cerrar la subasta.
- **Anti-sniping acotado a 30 s:** si entra una puja con menos de 30 segundos restantes, se suman hasta `+10 s` sin superar nunca los `30 s` restantes.
