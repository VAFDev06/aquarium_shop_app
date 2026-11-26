# Midori — In-Room Hotel Convenience Mart

A full-stack mobile e-commerce and room-delivery platform built with **Android (Kotlin, MVVM)** and **Spring Boot (Java 17, Raw JDBC, MySQL)**, featuring role-based operations for Hotel Guests, Delivery Staff, and Administrators, real-time STOMP WebSocket support chat, and Google Gemini 2.5 Flash AI product consultation and image recognition.

![Platform](https://img.shields.io/badge/Platform-Android%20%7C%20Spring%20Boot-2E7D32?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.0-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Java](https://img.shields.io/badge/Java-17-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.0.2-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?style=flat-square&logo=mysql&logoColor=white)
![Gemini AI](https://img.shields.io/badge/AI-Gemini%202.5%20Flash-4285F4?style=flat-square&logo=google&logoColor=white)

> **Project Status:** Active development / academic & portfolio capstone project (Android client + Spring Boot REST/WebSocket backend). Ready for local development and evaluation.

---

## Table of Contents

- [About the Project](#about-the-project)
- [Screenshots / Demo](#screenshots--demo)
- [Features](#features)
- [Tech Stack](#tech-stack)
- [System Architecture](#system-architecture)
- [Project Structure](#project-structure)
- [Prerequisites](#prerequisites)
- [Installation & Setup](#installation--setup)
- [Environment Variables](#environment-variables)
- [Database](#database)
- [API Overview](#api-overview)
- [Testing](#testing)
- [Deployment](#deployment)
- [Troubleshooting](#troubleshooting)
- [Roadmap](#roadmap)
- [License & Credits](#license--credits)

---

## About the Project

**Midori** (Midori Mart) is an in-room convenience mart application designed for partner hotels and resorts. Guests staying at partner properties can browse snacks, beverages, toiletries, household items, stationery, and travel essentials directly from their Android device and have orders delivered to their hotel room or reception desk.

### Problem Solved
Hotel guests frequently need snacks, drinks, or daily essentials late at night or during their stay without leaving the property. Traditional phone-based room service lacks live stock visibility, digital checkout, order tracking, and structured staff dispatch.

### Target Users
- **Hotel Guests (`ROLE_USER`)**: Browse products, get AI recommendations or scan items by camera, order directly to their hotel and room number, pay via COD/ZaloPay Sandbox/VISA simulation, track delivery status, review completed orders, and chat live with staff.
- **Delivery Staff (`ROLE_STAFF`)**: View incoming orders on a dedicated operations dashboard, claim orders, update delivery stages, respond to guest chat messages, and manage product stock.
- **Administrators (`ROLE_ADMIN`)**: Monitor revenue and top-selling products across time ranges, manage partner hotels, staff accounts, customer accounts, products, categories, blogs, orders, and live guest support conversations.

### Key Technical Highlights
- **Transactional Stock Control (Raw JDBC)**: Order placement locks product rows with `SELECT ... FOR UPDATE`, validates stock and address ownership, deducts inventory, creates order records, and removes purchased cart items inside a single atomic transaction with rollback on failure.
- **Silent JWT Refresh Flow**: Short-lived access tokens (15 minutes) paired with refresh tokens (7 days) with token-type isolation (`access` vs `refresh`) and automatic OkHttp interceptor refresh on the Android client.
- **RAG AI Sales Assistant & Multimodal Vision**: Injects live store inventory from MySQL into Google Gemini 2.5 Flash prompts for grounded product advice and supports camera/gallery product matching.
- **Full-Duplex Real-Time Chat**: STOMP over WebSocket (`/ws-chat`) backed by Spring's simple message broker and RxJava2 on Android.

---

## Screenshots / Demo

> **Note:** Real application screenshots and demo recordings have not been added to this repository yet.
>
> To add screenshots before showcasing the project, capture screens from the Android Emulator or a physical device, save them under `docs/screenshots/`, and link them in the table below.

| Role / Flow | Planned Screenshot Slot | Recommended File Path |
|---|---|---|
| Authentication | Splash & Login Screen | `docs/screenshots/auth-login.png` |
| Guest Storefront | Home Catalog, Search & Product Detail | `docs/screenshots/guest-home.png` |
| AI Assistant | AI Chat & Camera Product Recognition | `docs/screenshots/guest-ai-chat.png` |
| Checkout & Orders | Cart, Hotel/Room Checkout & Order Tracking | `docs/screenshots/guest-checkout.png` |
| Staff Operations | Staff Dashboard & Order Fulfillment | `docs/screenshots/staff-dashboard.png` |
| Admin Management | Admin Dashboard, Revenue Analytics & CRUD | `docs/screenshots/admin-dashboard.png` |

---

## Features

### Guest (`ROLE_USER`)
- **Authentication & Profile**: Register, login, edit profile (name, phone, avatar upload), and change password.
- **Product Discovery**: Browse home catalog, filter by category, search with price and rating filters, inspect multi-image product sliders, and read customer reviews.
- **Shopping Cart & Hotel Delivery Address**: Manage cart item quantities, select items for checkout, and manage hotel + room number delivery entries from active partner hotels.
- **Checkout & Payment**: Place orders with Cash on Delivery (COD), ZaloPay Sandbox v2 (`order_url` redirect + status query), or simulated VISA checkout.
- **Order Tracking & Reviews**: Track orders across Pending, Shipping, and Completed tabs; submit star ratings, comments, and up to 5 review images for completed orders.
- **Blog & Notifications**: Read published hotel guides/promotions and receive order lifecycle notifications.
- **Real-Time Support Chat**: Chat with shop staff/admin with text and image uploads over STOMP WebSocket.
- **AI Assistant & Image Scan**: Ask the Gemini-powered Midori assistant for product advice or take/pick a photo to identify matching in-stock products.

### Staff (`ROLE_STAFF`)
- **Operations Dashboard**: View real-time counts of New, Preparing, Delivering, and Completed orders.
- **Order Fulfillment**: Filter orders (`All`, `Confirmed`, `Preparing`, `Delivering`, `Completed`, `My Orders`), claim pending orders, and progress delivery statuses (`preparing` -> `delivering` -> `delivered_to_reception` -> `completed`).
- **Guest Support & Stock Updates**: Respond to guest chat conversations and update existing product inventory.

### Administrator (`ROLE_ADMIN`)
- **Revenue & Business Analytics**: Inspect paid revenue and order totals across Hourly, Daily, Weekly, Monthly, and Yearly breakdowns, plus Top Selling Products.
- **Full Resource Management (CRUD)**: Manage partner hotels, staff accounts, customer accounts (with active/inactive toggling), product categories, products (up to 4 images per product), and blog posts.
- **Centralized Support Inbox**: Monitor all guest conversations and reply in real time.

---

## Tech Stack

| Layer | Technology | Purpose |
|---|---|---|
| **Frontend (Mobile)** | Android Native (Kotlin 2.2.0, minSdk 28, targetSdk 34, compileSdk 36), XML ViewBinding, Material Components, Navigation Component, MVVM (`ViewModel`, `LiveData`), Glide 4.16.0, NafisBottomNav 5.0 | Mobile UI for Guest, Staff, and Admin roles |
| **Networking (Mobile)** | Retrofit 2.9.0, Gson Converter, OkHttp 4.12.0, StompProtocolAndroid 1.6.6, RxJava 2.2.21, Auth0 JWTDecode 2.0.2 | REST API calls, automatic token refresh, and STOMP WebSocket messaging |
| **Backend** | Java 17, Spring Boot 4.0.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-websocket`), Jackson | RESTful APIs, file uploads, and STOMP WebSocket broker (port `8081`) |
| **Database** | MySQL 8.0, `mysql-connector-j`, Raw JDBC (`Connection`, `PreparedStatement`, manual transactions) | Relational persistence across 15 tables and 2 analytical views |
| **Authentication & Security** | Spring Security, JJWT 0.11.5 (HS256 Access & Refresh JWTs), `BCryptPasswordEncoder` | Stateless JWT authentication, role-based access control (`ADMIN`, `STAFF`, `USER`), and password hashing |
| **AI** | Google Gemini 2.5 Flash REST API (`generateContent`) | Inventory-grounded sales chatbot (RAG) and multimodal product image recognition |
| **Payments** | ZaloPay Sandbox API v2 (HMAC-SHA256), COD, Simulated VISA endpoint | Checkout payment flows |
| **Build Tools** | Maven Wrapper (`3.9.14`), Gradle Wrapper (`9.1.0`), Android Gradle Plugin (`8.13.1`) | Reproducible backend and Android builds |

---

## System Architecture

```mermaid
flowchart TB
    User["Users (Hotel Guest / Staff / Admin)"]

    subgraph Android["Android Client (Midori — Kotlin MVVM)"]
        UI["Activities, Fragments & Adapters"]
        VM["ViewModels & Repositories"]
        HTTP["RetrofitClient + OkHttp Auth Interceptor"]
        WSClient["SocketManager (STOMP / RxJava2)"]
    end

    subgraph Backend["Spring Boot Backend (Backend_Midori — Port 8081)"]
        Security["SecurityConfig + JwtAuthFilter"]
        Controllers["22 REST Controllers (/api/**)"]
        Services["Business Services & GeminiService"]
        Broker["STOMP Message Broker (/ws-chat, /topic/**)"]
        Repos["Raw JDBC Repositories (DatabaseDA)"]
        Storage["Local Image Storage (/upload/**)"]
    end

    subgraph DataAndExternal["Data & External Services"]
        MySQL[("MySQL 8.0 (midorimart)")]
        Gemini["Google Gemini 2.5 Flash API"]
        ZaloPay["ZaloPay Sandbox v2 API"]
    end

    User --> UI
    UI --> VM
    VM --> HTTP
    VM --> WSClient

    HTTP -->|"HTTP REST + Bearer JWT"| Security
    WSClient <-->|"WebSocket STOMP"| Broker

    Security --> Controllers
    Controllers --> Services
    Controllers --> Repos
    Controllers --> Storage
    Controllers -->|"Broadcast Chat Events"| Broker
    Controllers -->|"Create / Query Payment"| ZaloPay
    Services --> Repos
    Services -->|"Text RAG & Vision HTTPS"| Gemini
    Repos <-->|"JDBC TCP :3306"| MySQL
```

---

## Project Structure

```text
Midori/
├── Backend_Midori/                           # Spring Boot 4.0.2 (Java 17, Maven) backend
│   ├── src/main/java/com/example/BEDACS3/
│   │   ├── Config/                           # PhotoConfig, WebSocketConfig, ZaloPayConfig, HMACUtil, FileStorageUtil
│   │   ├── Database/                         # DatabaseDA (JDBC connection configuration)
│   │   ├── Repository/                       # Repository interfaces, entities, and Raw JDBC implementations
│   │   ├── Service/                          # Auth, Product, Blog, Chat, Review, Statistics, and GeminiService
│   │   ├── controller/                       # 22 REST controllers (Auth, Storefront, Cart, Order, Staff, Admin, AI, Chat)
│   │   └── security/                         # SecurityConfig, JwtAuthFilter, JwtUtils
│   ├── src/main/resources/
│   │   ├── application.properties            # Externalized server, DB, JWT, AI, ZaloPay, and upload config
│   │   └── db_migration.sql                  # Historical hotel/staff migration reference script
│   ├── src/test/java/com/example/BEDACS3/    # JUnit 5 context & security/storage unit tests
│   ├── upload/                               # Local uploaded static images served at /upload/**
│   ├── midorimart.sql                        # Full MySQL 8.0 schema and sample dataset
│   ├── .env.example                          # Environment variables template
│   ├── pom.xml                               # Maven dependencies and Spring Boot build config
│   └── mvnw / mvnw.cmd                       # Maven Wrapper scripts
├── Midori/                                   # Android application (Kotlin, Gradle)
│   ├── app/src/main/java/com/example/dacs3/
│   │   ├── Token/                            # TokenManager (SharedPreferences session helper)
│   │   ├── adapter/                          # RecyclerView adapters for Guest, Staff, and Admin screens
│   │   ├── api/                              # Retrofit ApiService interface
│   │   ├── model/                            # Request/response DTOs
│   │   ├── network/                          # RetrofitClient (silent JWT refresh) & SocketManager (STOMP)
│   │   ├── repository/                       # Client-side repositories
│   │   ├── ui/                               # Activities & Fragments (auth, home, cart, checkout, Order, blog, chat, notification, profile, staff, admin)
│   │   ├── util/                             # LocaleHelper & UiState
│   │   └── viewmodel/                        # MVVM ViewModels & Factories
│   ├── app/src/main/res/                     # Layouts, drawables, navigation graph, and localized strings
│   ├── app/build.gradle                      # App build config (BuildConfig API/WS/Upload hosts)
│   ├── gradle/libs.versions.toml             # Gradle version catalog
│   └── gradlew / gradlew.bat                 # Gradle Wrapper scripts
├── docs/code-learning/                       # Detailed technical walkthroughs (Vietnamese)
│   ├── 04-database-design.md                 # Database schema & relationships guide
│   ├── 05-api-reference.md                   # Detailed REST & WebSocket API reference
│   └── flows/                                # End-to-end execution flow breakdowns
├── .gitignore                                # Root ignore rules for Java, Android, IDE, and secret files
└── README.md
```

---

## Prerequisites

Install the following tools before running the project:

- **JDK 17 or newer** (Backend compiles for Java 17; Android compiles with Java 11 compatibility; verified on JDK 23)
- **MySQL Server 8.0+** (running on port `3306`, or update `DB_URL`)
- **Android Studio** (supporting Android Gradle Plugin `8.13.1`, Gradle `9.1.0`, and **Android SDK 36**)
- **Android Emulator** (API 28+) or physical Android device (Android 9.0+)
- **Optional External API Keys**:
  - Google Gemini API key (for AI Chat and Camera Product Recognition)
  - ZaloPay Sandbox credentials (for ZaloPay online checkout)

> Both `Backend_Midori` (Maven Wrapper `mvnw` / `mvnw.cmd`) and `Midori` (Gradle Wrapper `gradlew` / `gradlew.bat`) include build wrappers, so global Maven/Gradle installations are optional.

---

## Installation & Setup

### 1. Clone the Repository

```bash
git clone https://github.com/VAFDev06/midori-convenience-store-app.git
cd midori-convenience-store-app
```

### 2. Create the MySQL Database & Import Schema

Create the `midorimart` database and import `Backend_Midori/midorimart.sql`:

```bash
mysql -u root -p -e "CREATE DATABASE IF NOT EXISTS midorimart CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
mysql -u root -p midorimart < Backend_Midori/midorimart.sql
```

> **Note:** On Windows PowerShell, use:
> ```powershell
> Get-Content .\Backend_Midori\midorimart.sql -Raw | mysql -u root -p midorimart
> ```
> Or import `Backend_Midori/midorimart.sql` using MySQL Workbench / phpMyAdmin.

### 3. Configure Backend Environment Variables

Copy the example environment file and fill in your local values:

```bash
cd Backend_Midori
cp .env.example .env
```

Edit `Backend_Midori/.env` with your MySQL password, a strong `JWT_SECRET` (at least 32 characters), and optional Gemini / ZaloPay keys. Spring Boot automatically loads `./.env` (or `src/main/resources/application-local.properties` / OS environment variables) when started from `Backend_Midori/`.

### 4. Build & Start the Backend Server

**Windows (PowerShell):**
```powershell
cd Backend_Midori
.\mvnw.cmd spring-boot:run
```

**macOS / Linux:**
```bash
cd Backend_Midori
./mvnw spring-boot:run
```

The backend API and STOMP WebSocket server will start at `http://localhost:8081`.

### 5. Configure & Run the Android App

1. Open the `Midori/` directory in **Android Studio** (or ensure `Midori/local.properties` points to your local Android SDK, e.g., `sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk`).
2. **Backend Host Configuration**:
   - By default, the Android app connects to `10.0.2.2:8081` (Android Emulator alias for host `localhost:8081`).
   - To run on a **physical Android device** over LAN, add the following line to `Midori/gradle.properties` or pass it as a Gradle flag:
     ```properties
     API_BASE_HOST=192.168.1.100:8081
     ```
     Or via CLI:
     ```powershell
     cd Midori
     .\gradlew.bat assembleDebug -PAPI_BASE_HOST=192.168.1.100:8081
     ```
3. Sync Gradle and run the `app` configuration on an Android Emulator (API 28+) or physical device.

### 6. Access the System

- **Backend Base URL (Host):** `http://localhost:8081/api`
- **Backend Base URL (Android Emulator):** `http://10.0.2.2:8081/api`
- **WebSocket Endpoint:** `ws://localhost:8081/ws-chat/websocket`
- **Uploaded Media:** `http://localhost:8081/upload/<filename>`
- Register a new guest account directly in the Android app (`Register` screen), or assign `roleid = 1` (`admin`) / `roleid = 2` (`staff`) in the `users` table for Admin/Staff testing.

---

## Environment Variables

### Backend (`Backend_Midori/.env` or OS Environment)

| Variable | Description | Required | Example |
|---|---|---|---|
| `SERVER_PORT` | HTTP port for Spring Boot server | No (default `8081`) | `8081` |
| `DB_URL` | JDBC connection URL for MySQL database | Yes | `jdbc:mysql://localhost:3306/midorimart` |
| `DB_USERNAME` | MySQL username | Yes | `root` |
| `DB_PASSWORD` | MySQL password | Yes | `your_mysql_password` |
| `JWT_SECRET` | HS256 signing secret (minimum 32 characters / 256-bit) | Yes (in prod) | `replace-with-a-32-plus-char-random-secret` |
| `JWT_EXPIRATION_MS` | Access token lifetime in milliseconds | No (default `900000` / 15m) | `900000` |
| `JWT_REFRESH_EXPIRATION_MS` | Refresh token lifetime in milliseconds | No (default `604800000` / 7d) | `604800000` |
| `GEMINI_API_KEY` | Google Gemini API key for AI chat & image scan | Optional (required for AI features) | `your_gemini_api_key` |
| `GEMINI_API_URL` | Gemini REST endpoint URL | No | `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent` |
| `ZALOPAY_APP_ID` | ZaloPay Sandbox application ID | Optional (required for ZaloPay) | `your_zalopay_app_id` |
| `ZALOPAY_KEY1` | ZaloPay Sandbox MAC signing key 1 | Optional (required for ZaloPay) | `your_zalopay_key1` |
| `ZALOPAY_KEY2` | ZaloPay Sandbox callback verification key 2 | Optional | `your_zalopay_key2` |
| `ZALOPAY_CREATE_ORDER_URL` | ZaloPay create-order endpoint | No | `https://sb-openapi.zalopay.vn/v2/create` |
| `ZALOPAY_QUERY_ORDER_URL` | ZaloPay query-status endpoint | No | `https://sb-openapi.zalopay.vn/v2/query` |
| `ZALOPAY_CALLBACK_URL` | Public callback URL sent to ZaloPay | No | `https://your-domain.example.com/api/payment/zalopay-callback` |
| `UPLOAD_DIR` | Local directory for storing uploaded images | No (default `upload`) | `upload` |
| `CORS_ALLOWED_ORIGINS` | Comma-separated allowed CORS origin patterns | No (default `*`) | `http://localhost:3000,http://10.0.2.2:8081` |

### Android (`Midori/gradle.properties` or `-P` CLI property)

| Property | Description | Required | Example |
|---|---|---|---|
| `API_BASE_HOST` | Host and port of `Backend_Midori` (generates `BuildConfig.API_BASE_URL`, `UPLOAD_BASE_URL`, and `WS_URL`) | No (default `10.0.2.2:8081`) | `192.168.1.100:8081` |

---

## Database

- **DBMS:** MySQL 8.0 (`midorimart`)
- **Access Strategy:** Direct Raw JDBC (`DatabaseDA.java` + `*RepositoryImpl.java`) without JPA/Hibernate.
- **Schema Initialization:** Full schema and sample data are provided in [`Backend_Midori/midorimart.sql`](Backend_Midori/midorimart.sql). An older incremental migration script exists at [`Backend_Midori/src/main/resources/db_migration.sql`](Backend_Midori/src/main/resources/db_migration.sql) for historical reference (do not run it on top of a fresh `midorimart.sql` import).

### Core Table Groups (15 Tables + 2 Views)
- **Identity & Access:** `roles`, `users` (`users.roleid -> roles.id`; `1=admin`, `2=staff`, `3=user`)
- **Hotels & Delivery Locations:** `hotels`, `address` (`address.userId -> users.id`, `address.hotel_id -> hotels.id`)
- **Catalog & Feedback:** `categories`, `products`, `product_images`, `reviews`
- **Shopping & Fulfillment:** `cart`, `orders` (`userId`, `addressid`, `staff_id`), `orderdetails`
- **Content & Communication:** `categories_blog`, `blogs`, `conversations`, `messages`, `notifications`
- **Analytical Views:** `view_revenue_by_hotel`, `view_staff_orders`

For detailed entity relationships and column specifications, see [`docs/code-learning/04-database-design.md`](docs/code-learning/04-database-design.md).

---

## API Overview

All protected endpoints require an `Authorization: Bearer <access_token>` header.

| API Group | Base Path | Access Role | Summary |
|---|---|---|---|
| **Authentication** | `/api/auth` | Public | Login, register (`ROLE_USER`), and refresh access token |
| **Storefront & Reviews** | `/api/home`, `/api/reviews` | Authenticated | Browse products, view details & reviews, submit verified order reviews |
| **Blogs** | `/api/blogs` | Authenticated | List published hotel guides and promotions |
| **User Profile & Addresses** | `/api/user` | Authenticated | Profile & order counts, avatar/info update, password change, hotel room addresses |
| **Cart** | `/api/cart` | Authenticated | Add, view, update quantity, and remove items (scoped to owner) |
| **Orders & Payments** | `/api/order`, `/api/payment` | Authenticated | Place COD/VISA/ZaloPay orders, query ZaloPay status, view order history & items |
| **Notifications** | `/api/notifications` | Authenticated | Retrieve current user's order notifications |
| **Guest Chat & AI** | `/api/chat`, `/api/ai-chat`, `/api/ai` | Authenticated | Guest support chat, image uploads, Gemini AI text advisor & product image recognition |
| **Staff Operations** | `/api/staff` | `STAFF`, `ADMIN` | Staff metrics, order lists, claim order, update delivery status |
| **Support Chat Management** | `/api/admin/chat` | `STAFF`, `ADMIN` | List guest conversations, view history, send replies, mark read |
| **Product Management** | `/api/admin/products`, `/api/products` | `STAFF`, `ADMIN` | Create, update, deactivate/delete products with image uploads |
| **Admin Management** | `/api/admin/{hotels,staff,users,blogs,categories,statistics}` | `ADMIN` | Full CRUD operations and multi-period revenue/top-product analytics |
| **Real-Time WebSocket** | `/ws-chat` | WebSocket (STOMP) | Subscriptions on `/topic/chat/{userId}`, `/topic/chat/{userId}_{adminId}`, `/topic/admin/conversations` |
| **Static Media** | `/upload/**` | Public | Serves uploaded product, avatar, review, blog, and chat images |

For full endpoint payloads and request/response examples, see [`docs/code-learning/05-api-reference.md`](docs/code-learning/05-api-reference.md).

---

## Testing

### Automated Tests

**Backend (JUnit 5 + Spring Boot Test):**
```powershell
cd Backend_Midori
.\mvnw.cmd test
```
Runs `Bedacs3ApplicationTests` (Spring context startup verification) and `SecurityAndStorageTests` (JWT access/refresh token isolation and upload path traversal / file type validation).

**Backend Package Build:**
```powershell
cd Backend_Midori
.\mvnw.cmd clean package
```

**Android Unit Tests & Debug APK Build:**
```powershell
cd Midori
.\gradlew.bat testDebugUnitTest assembleDebug
```

**Android Instrumented Tests (requires running Emulator or connected device):**
```powershell
cd Midori
.\gradlew.bat connectedDebugAndroidTest
```

### Manual Verification Checklist
1. Start MySQL and `Backend_Midori` on port `8081`.
2. Verify unauthenticated requests to `/api/home/products`, `/api/admin/chat/conversations`, and `/api/admin/statistics/overview` return `403`.
3. Register/login as Guest (`ROLE_USER`), verify catalog browsing, cart management, address creation, checkout, and denial (`403`) on `/api/staff/**` and `/api/admin/**`.
4. Login as Staff (`ROLE_STAFF`), verify order claiming, delivery status transitions, product edits, and guest support chat.
5. Login as Admin (`ROLE_ADMIN`), verify revenue statistics, CRUD management screens, and real-time chat.

---

## Deployment

This repository **does not currently include** Dockerfiles, Kubernetes manifests, or CI/CD deployment workflows. It is configured for local development and manual builds.

To produce deployable artifacts manually:
- **Backend executable JAR:**
  ```bash
  cd Backend_Midori
  ./mvnw clean package -DskipTests
  # Artifact: Backend_Midori/target/BEDACS3-0.0.1-SNAPSHOT.jar
  java -jar target/BEDACS3-0.0.1-SNAPSHOT.jar
  ```
- **Android APK:**
  ```bash
  cd Midori
  ./gradlew assembleRelease -PAPI_BASE_HOST=your-production-domain.com
  ```

> **Production Readiness Notes:** Before deploying publicly to production, put the backend behind HTTPS/TLS (disable `android:usesCleartextTraffic`), set strong `JWT_SECRET` and `DB_PASSWORD` values, configure explicit `CORS_ALLOWED_ORIGINS`, enable R8 minification in `Midori/app/build.gradle`, replace the simulated VISA endpoint with a real payment provider, and sanitize sample seed data in `midorimart.sql`.

---

## Troubleshooting

- **Backend cannot connect to MySQL (`Access denied` or `Communications link failure`):**
  - Confirm MySQL is running on port `3306` and database `midorimart` exists.
  - Verify `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` in `Backend_Midori/.env` (or OS environment variables).
- **Port `8081` is already in use:**
  - Stop the existing process occupying port `8081`, or set `SERVER_PORT=8082` in `.env` and update `API_BASE_HOST=10.0.2.2:8082` in `Midori/gradle.properties`.
- **Android app cannot reach the backend:**
  - On the Android Emulator, keep the default `10.0.2.2:8081` (not `localhost`).
  - On a physical device, connect both machines to the same Wi-Fi network, allow port `8081` through the firewall, and set `-PAPI_BASE_HOST=<your-lan-ip>:8081`.
- **AI Chat or Image Scan returns a configuration message / empty results:**
  - Set a valid `GEMINI_API_KEY` in `Backend_Midori/.env` and restart the backend.
- **ZaloPay checkout fails:**
  - Ensure `ZALOPAY_APP_ID`, `ZALOPAY_KEY1`, and `ZALOPAY_KEY2` are configured in `Backend_Midori/.env`.
- **Android build fails with missing SDK (`SDK location not found`):**
  - Create `Midori/local.properties` containing `sdk.dir=/path/to/Android/Sdk` or open `Midori/` in Android Studio to generate it automatically.
- **Errors when running `db_migration.sql` on MySQL 8.0:**
  - `db_migration.sql` is a legacy script containing MariaDB syntax (`ADD/DROP COLUMN IF EXISTS`). For fresh setups, import `Backend_Midori/midorimart.sql` only.

---

## Roadmap

Items below reflect incomplete or partially implemented features directly present in the current codebase:

- Wire an in-app Language Switcher in `ProfileFragment` to connect the existing `LocaleHelper` and multi-language string resources (`values-en`, `values-vi`, `values-ja`, `values-ko`, `values-zh`).
- Implement the Forgot Password flow (currently an unwired button in `activity_login.xml`).
- Replace raw `DriverManager.getConnection()` calls in `DatabaseDA` with a connection pool (HikariCP) and resolve N+1 query loops in product/blog/chat/review services.
- Add STOMP `ChannelInterceptor` JWT authentication and per-user topic authorization on `/ws-chat`.
- Add server-side refresh token revocation/rotation and enforce `users.status = 1` checks during login and JWT validation.
- Replace simulated VISA checkout with a real payment gateway integration and enforce database-backed idempotency for ZaloPay transactions.
- Migrate Android token storage from plain `SharedPreferences` to `EncryptedSharedPreferences` and enable R8/ProGuard for release builds.

---

## License & Credits

### License
No `LICENSE` file is currently present in this repository. All rights remain with the project author(s) until a license is explicitly added.

### Credits & Open-Source Libraries
- **Backend:** [Spring Boot](https://spring.io/projects/spring-boot), [Spring Security](https://spring.io/projects/spring-security), [JJWT](https://github.com/jwtk/jjwt), [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/)
- **Android:** [AndroidX & Jetpack](https://developer.android.com/jetpack), [Retrofit & OkHttp](https://square.github.io/retrofit/), [Glide](https://github.com/bumptech/glide), [StompProtocolAndroid](https://github.com/NaikSoftware/StompProtocolAndroid), [NafisBottomNav](https://github.com/Foysalofficial/NafisBottomNav), [JWTDecode.Android](https://github.com/auth0/JWTDecode.Android)
- **AI & Payments:** Google Gemini API, ZaloPay OpenAPI Sandbox
