# ShopZosh – E-commerce Platform (Backend)

A robust, secure REST API built with Spring Boot 4.0, Java 17, MySQL, and JWT authentication. Powers the [ShopZosh Frontend](https://github.com/shindeshrutik2005/shopzosh-frontend) with complete e-commerce functionality.

## Project Overview

ShopZosh Backend provides all server-side capabilities for the ShopZosh E-commerce Platform: product catalog, shopping cart, wishlist, order management, payment processing (Razorpay), inventory tracking, and admin operations. It follows a layered architecture with clear separation of concerns.

**Live URLs:**
- Backend API: `http://localhost:5454`
- Frontend: `http://localhost:3001` ([Frontend Repo](https://github.com/shindeshrutik2005/shopzosh-frontend))

## Technologies Used

| Category | Technologies |
|----------|--------------|
| **Framework** | Spring Boot 4.0.10, Spring Web MVC, Spring Data JPA |
| **Security** | Spring Security 6, JWT (jjwt 0.11.5), BCrypt |
| **Database** | MySQL 8.0, Hibernate 7.2, HikariCP |
| **Build** | Maven, Java 17 |
| **Payment** | Razorpay Java SDK 1.4.8 |
| **Validation** | Bean Validation (Hibernate Validator) |
| **Testing** | JUnit 5, Spring Boot Test, MockMvc |
| **Utilities** | Lombok, Spring Boot DevTools |

## Backend Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                      Controller Layer                        │
│  REST endpoints → Request validation → Delegate to Service   │
├─────────────────────────────────────────────────────────────┤
│                       Service Layer                          │
│  Business logic, transactions, orchestration                │
├─────────────────────────────────────────────────────────────┤
│                      Repository Layer                        │
│  JPA Repositories → Database queries, persistence           │
├─────────────────────────────────────────────────────────────┤
│                        Entity Layer                          │
│  JPA Entities → Database mapping, relationships             │
└─────────────────────────────────────────────────────────────┘
```

### Layer Responsibilities

| Layer | Packages | Responsibility |
|-------|----------|----------------|
| **Controller** | `com.zosh.controller` | HTTP endpoints, request/response mapping, auth checks |
| **Service** | `com.zosh.service` + `Impl` | Business logic, transactions, cross-entity operations |
| **Repository** | `com.zosh.repository` | Data access, custom queries, JPA methods |
| **Entity** | `com.zosh.model` | Database tables, relationships, constraints |
| **Request/Response** | `com.zosh.request` / `response` | DTOs for API contracts |
| **Config** | `com.zosh.config` | Security, JWT, CORS, Admin initializer |
| **Exception** | `com.zosh.exception` | Global error handling, custom exceptions |

## Database Configuration

**Default (application.properties):**
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce_database
spring.datasource.username=root
spring.datasource.password=${DATABASE_PASSWORD}
spring.jpa.hibernate.ddl-auto=update
```

**Secure Local Profile (application-local.properties – gitignored):**
- Activated with `-Dspring.profiles.active=local`
- Contains actual credentials for local development
- Never committed to Git

**Required Environment Variables:**
| Variable | Description | Default |
|----------|-------------|---------|
| `DATABASE_PASSWORD` | MySQL root password | Required |
| `JWT_SECRET` | JWT signing key (256+ bits) | Required |
| `ADMIN_EMAIL` | Admin account email | admin@shopzosh.com |
| `ADMIN_PASSWORD` | Admin account password | admin123 |
| `RAZORPAY_KEY_ID` | Razorpay test key ID | Optional |
| `RAZORPAY_KEY_SECRET` | Razorpay test key secret | Optional |
| `FRONTEND_BASE_URL` | Frontend URL for callbacks | http://localhost:3001 |

## JWT Authentication & Authorization

- **Algorithm:** HS256
- **Token Header:** `Authorization: Bearer <token>`
- **Roles:** `ROLE_USER`, `ROLE_ADMIN`
- **Endpoints:**
  - `POST /auth/signup` – Register new user (auto-creates cart)
  - `POST /auth/signin` – Login, returns JWT
  - All `/api/**` except public GET endpoints require valid JWT
  - Admin endpoints require `ROLE_ADMIN` via `@PreAuthorize`

**Security Config:** `AppConfig.java` – Stateless session, CORS for localhost:3000/3001/5173/4200

## Core Domain Features

### Product Management
- **Entities:** `Product`, `Category`, `Size`
- **Public:** Listing with filters (category, color, size, price, discount, stock), search, autocomplete, details
- **Admin:** Create, update (with category string handling), delete, inventory tracking
- **Search:** Word-splitting, gender/color/category extraction, scoring, AND logic

### Cart & Wishlist
- **Cart:** Persistent per user, size-aware items, quantity updates, inventory validation
- **Wishlist:** Add/remove, move to cart
- **Endpoints:** `GET/POST/PUT/DELETE /api/cart/**`

### Order Management
- **Flow:** PENDING → PLACED → CONFIRMED → SHIPPED → OUT_FOR_DELIVERY → DELIVERED
- **Customer:** Create order, view history, view details, cancel (if pending)
- **Admin:** View all, update status, cancel, delete
- **Payment Integration:** Razorpay payment links per order

### Inventory Management (Admin)
- **Endpoints:** `GET /api/admin/inventory`, `GET /api/admin/inventory/low-stock`, `PUT /api/admin/inventory/{productId}/stock`
- **Features:** Stock status cards (Low/Medium/High), category filters, size-wise quantities, total stock calculation

### Razorpay Payment Integration
- **Endpoints:**
  - `POST /api/payments/{orderId}` – Create payment link (test mode only)
  - `GET /api/payments` – Verify callback (signature validation)
- **Configuration:** Requires `RAZORPAY_KEY_ID` and `RAZORPAY_KEY_SECRET` (test credentials: `rzp_test_*`)
- **Flow:** Order → Payment Link → Customer Pays → Callback Verification → Order Status Update
- **Security:** Signature verification, amount validation, status reconciliation

## REST API Endpoints

### Authentication
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/auth/signup` | Public | Register user |
| POST | `/auth/signin` | Public | Login, get JWT |

### Products (Public)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/products` | List with filters (category, colors, sizes, price, discount, sort, stock, pagination) |
| GET | `/api/products/{productId}` | Product details |
| GET | `/api/products/category/{category}` | Products by category |
| GET | `/api/products/search` | Search products (query, sort, pagination) |
| GET | `/api/products/search/suggestions` | Autocomplete suggestions |

### Products (Admin)
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/products` | ADMIN | Create product |
| PUT | `/api/products/{productId}` | ADMIN | Update product |
| DELETE | `/api/products/{productId}` | ADMIN | Delete product |

### Categories
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/api/categories` | Public | All categories |
| GET | `/api/categories/{categoryId}` | Public | Category by ID |
| POST | `/api/categories` | ADMIN | Create category |
| PUT | `/api/categories/{categoryId}` | ADMIN | Update category |
| DELETE | `/api/categories/{categoryId}` | ADMIN | Delete category |

### Cart (User)
| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/cart` | Get user's cart |
| POST | `/api/cart/add` | Add item to cart |
| PUT | `/api/cart/items/{cartItemId}` | Update cart item quantity |
| DELETE | `/api/cart/items/{cartItemId}` | Remove cart item |

### Orders
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/orders/create/{addressId}` | USER | Create order from cart |
| GET | `/api/orders/user` | USER | User's order history |
| GET | `/api/orders/{orderId}` | USER | Order details |
| PUT | `/api/orders/{orderId}/cancel` | USER | Cancel own order |
| GET | `/api/orders/admin` | ADMIN | All orders |
| GET | `/api/orders/admin/cancelled` | ADMIN | Cancelled paid orders |
| PUT | `/api/orders/{orderId}/placed` | ADMIN | Status: Placed |
| PUT | `/api/orders/{orderId}/confirmed` | ADMIN | Status: Confirmed |
| PUT | `/api/orders/{orderId}/shipped` | ADMIN | Status: Shipped |
| PUT | `/api/orders/{orderId}/out-for-delivery` | ADMIN | Status: Out for Delivery |
| PUT | `/api/orders/{orderId}/delivered` | ADMIN | Status: Delivered |
| PUT | `/api/orders/admin/{orderId}/cancel` | ADMIN | Admin cancel order |
| DELETE | `/api/orders/{orderId}` | ADMIN | Delete order |

### Payments
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| POST | `/api/payments/{orderId}` | USER | Create Razorpay payment link |
| GET | `/api/payments` | USER | Verify payment callback |

### Inventory (Admin)
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/api/admin/inventory` | ADMIN | All inventory items |
| GET | `/api/admin/inventory/low-stock` | ADMIN | Low stock items only |
| PUT | `/api/admin/inventory/{productId}/stock` | ADMIN | Update size-specific stock |

### Admin Dashboard & Customers
| Method | Endpoint | Auth | Description |
|--------|----------|------|-------------|
| GET | `/api/admin/dashboard/stats` | ADMIN | Dashboard statistics |
| GET | `/api/admin/customers` | ADMIN | All customers |

## Project Folder Structure

```
shopzosh-backend/
├── src/
│   ├── main/
│   │   ├── java/com/zosh/
│   │   │   ├── config/           # Security, JWT, Admin initializer
│   │   │   ├── controller/       # REST controllers
│   │   │   ├── enums/            # Role enum
│   │   │   ├── exception/        # Custom exceptions, global handler
│   │   │   ├── model/            # JPA entities
│   │   │   ├── repository/       # JPA repositories
│   │   │   ├── request/          # Request DTOs
│   │   │   ├── response/         # Response DTOs
│   │   │   ├── service/          # Service interfaces
│   │   │   │   └── Impl/         # Service implementations
│   │   │   ├── util/             # EmailNormalizer
│   │   │   └── EcommerceBackendApplication.java
│   │   └── resources/
│   │       ├── application.properties        # Git-tracked, placeholders
│   │       └── application-local.properties  # Gitignored, actual credentials
│   └── test/
│       └── java/com/zosh/       # Integration tests (12 tests)
├── pom.xml
├── mvnw / mvnw.cmd
├── .gitignore
└── README.md
```

## Installation & Startup

### Prerequisites
- Java 17+
- Maven 3.9+
- MySQL 8.0+ (database `ecommerce_database` must exist)
- Frontend running on `http://localhost:3001` ([Frontend Repo](https://github.com/shindeshrutik2005/shopzosh-frontend))

### Database Setup
```sql
CREATE DATABASE ecommerce_database CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### Environment Variables (Required)
```bash
export DATABASE_PASSWORD=your_mysql_root_password
export JWT_SECRET=your_256_bit_secret_key_min_32_chars
export ADMIN_EMAIL=admin@shopzosh.com
export ADMIN_PASSWORD=admin123
# Optional for payment testing:
export RAZORPAY_KEY_ID=rzp_test_xxx
export RAZORPAY_KEY_SECRET=xxx
```

### Run with Secure Local Profile (Recommended)
```bash
# Clone
git clone https://github.com/shindeshrutik2005/shopzosh-backend.git
cd shopzosh-backend

# Create application-local.properties in src/main/resources/ with your credentials
# (see Secure Local Profile Configuration below)

# Start backend on port 5454
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run -DskipTests
```

### Secure Local Profile Configuration

Create `src/main/resources/application-local.properties` (gitignored):
```properties
# MySQL
spring.datasource.url=jdbc:mysql://localhost:3306/ecommerce_database
spring.datasource.username=root
spring.datasource.password=your_actual_password
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

# JPA
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false

# JWT (256+ bits for HS256)
jwt.secret=your_secure_jwt_secret_key_min_256_bits

# Admin
app.admin.email=admin@shopzosh.com
app.admin.password=admin123

# Frontend
app.frontend.base-url=http://localhost:3001

# Razorpay (test credentials)
razorpay.key.id=${RAZORPAY_KEY_ID:}
razorpay.key.secret=${RAZORPAY_KEY_SECRET:}
```

**Activate:** `-Dspring.profiles.active=local` or `SPRING_PROFILES_ACTIVE=local`

### Build & Test
```bash
# Compile and run tests
./mvnw test

# Package JAR
./mvnw package -DskipTests
```

## Frontend Repository

**GitHub:** https://github.com/shindeshrutik2005/shopzosh-frontend

The frontend consumes all endpoints documented above and provides:
- Customer shopping experience (React 19, Redux, MUI, Tailwind)
- Admin management interface
- Responsive design, 35 passing tests

---

**License:** MIT