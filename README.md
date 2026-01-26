# Movie Booking Platform

A microservices-based movie ticket booking platform built with Spring Boot, Spring Cloud Gateway, Kafka, Redis, and PostgreSQL.

## 🏗️ Architecture

### System Overview

```
┌─────────────────────────────────────────────────────────────┐
│                      API Gateway (8080)                     │
│              Spring Cloud Gateway + Eureka                   │
└──────────────┬──────────────────────────────────────────────┘
               │
    ┌──────────┼──────────┬──────────┐
    │          │          │          │
┌───▼───┐  ┌───▼───┐  ┌───▼───┐  ┌───▼───┐
│ User  │  │Booking│  │ Admin │  │Payment│
│Service│  │Service│  │Service│  │Service│
│(8081) │  │(8082) │  │(8083) │  │(8084) │
└───────┘  └───┬───┘  └───────┘  └───┬───┘
               │                     |
    ┌──────────┼─────────┐           |
    │          │         │           |
┌───▼────┐ ┌───▼───┐ ┌───▼───┐       |
│Postgres│ │ Redis │ │Kafka  │_______|
│(5432)  │ │(6379) │ │(9092) │ 
└────────┘ └───────┘ └───────┘ 
```

### Modules

1. **api-gateway** - Spring Cloud Gateway for routing requests and user authorization.
2. **booking-service** - Core booking logic with seat management
3. **user-service** - User registration and authentication
4. **admin-service** - Admin operations for managing inventory
5. **payment-service** - Payment processing via Kafka
6. **eureka-server** - Service discovery and load balancing

## 🔄 System Flow

### End-to-End Booking Flow

```
1. User Request → API Gateway
   ↓
2. API Gateway → Booking Service (via Eureka)
   ↓
3. Get Seat Availability
   - Query PostgreSQL for seats
   - Return real-time seat status
   ↓
4. Create Booking
   - Acquire Redis locks for seats
   - Lock seats in database (pessimistic lock)
   - Mark seats as LOCKED
   - Create PENDING booking
   ↓
5. Initialize Payment
   - Publish payment request to Kafka (payment-initiation topic)
   ↓
6. Payment Service (Kafka Consumer)
   - Consumes payment request
   - Processes payment (mock gateway)
   - Publishes status to Kafka (payment-status topic)
   ↓
7. Booking Service (Kafka Consumer)
   - Consumes payment status
   - If SUCCESS: Mark booking as CONFIRMED, seats as BOOKED
   - If FAILED: Mark booking as CANCELLED, release seats
   - Release Redis locks
```

### Request Flow Diagram

```
Client → API Gateway → Eureka → Service Instance
                          ↓
                    Load Balanced
```

## 📦 Module Details

### 1. API Gateway (Port 8080)

**Purpose:** Single entry point for all client requests

**Routes:**
- `/api/v1/users/**` → `user-service`
- `/api/v1/bookings/**` → `booking-service`
- `/api/v1/admin/**` → `admin-service`

**Features:**
- Service discovery via Eureka
- Load balancing using `lb://` protocol
- No authentication for the time being.

### 2. Booking Service (Port 8082)

**Purpose:** Core booking functionality

**Endpoints:**
- `GET /api/v1/bookings/availability?showId={id}` - Get seat availability
- `POST /api/v1/bookings` - Create booking
- `POST /api/v1/bookings/payment/initiate` - Initialize payment

**Key Components:**
- `BookingServiceImpl` - Main service orchestrator
- `BookingHelperService` - Helper methods for booking operations
- `RedisService` - Distributed locking
- `KafkaProducerService` - Publishes payment requests
- `KafkaConsumerService` - Consumes payment status updates

**Technologies:**
- PostgreSQL for persistence
- Redis for distributed locking
- Kafka for async payment processing
- Flyway for database migrations

### 3. Payment Service (Port 8084)

**Purpose:** Process payments asynchronously

**Components:**
- `PaymentProcessorService` - Kafka consumer for payment requests
- `KafkaProducerService` - Publishes payment status

**Flow:**
1. Consumes `payment-initiation` topic
2. Processes payment (mock implementation)
3. Publishes `payment-status` topic

**Future Enhancements (commented in code):**
- Integrate actual payment gateway (Razorpay, etc.)
- Add payment service database for analytics

### 4. User Service (Port 8081)

**Purpose:** User registration and login

**Endpoints:**
- `POST /api/v1/users/register` - Register new user
- `POST /api/v1/users/login` - User login

### 5. Admin Service (Port 8083)

**Purpose:** Admin operations for managing movies, theaters, shows, seats

**Endpoints:**
- `GET /api/v1/admin/movies` - Manage movies
- `POST /api/v1/admin/theaters` - Add theaters
- `DELETE /api/v1/admin/shows/{id}` - Delete shows

### 6. Eureka Server (Port 8761)

**Purpose:** Service discovery and registry

**Features:**
- Service registration
- Health monitoring
- Load balancing support

## 🔐 Concurrency Control

### Two-Layer Locking Strategy

**1. Redis Distributed Lock:**
- Prevents concurrent seat selection across service instances
- Lock key: `seat:lock:{seatId}`
- TTL: 10 minutes (auto-expires)
- Atomic operation: `SETNX` (SET if Not exists)

**2. Database Pessimistic Lock:**
- Ensures data consistency at database level
- Uses `@Lock(LockModeType.PESSIMISTIC_WRITE)`
- Prevents race conditions in database transactions

### Lock Flow

```
User A requests seat A1:
1. Try Redis lock → Success ✅
2. Try DB lock → Success ✅
3. Mark seat as LOCKED
4. Create booking

User B requests seat A1 (same time):
1. Try Redis lock → FAILED ❌ (User A has it)
2. Exception: "Seat A1 is currently being booked"
```

## 📡 Kafka Message Flow

### Topics

1. **payment-initiation** (Producer: Booking Service, Consumer: Payment Service)
   ```json
   {
     "bookingId": 123,
     "amount": 500.00,
     "paymentMethod": "CREDIT_CARD",
     "paymentToken": "tok_xxxxx"
   }
   ```

2. **payment-status** (Producer: Payment Service, Consumer: Booking Service)
   ```json
   {
     "bookingId": 123,
     "transactionId": "TXN_ABC123",
     "paymentStatus": "SUCCESS" // or "FAILED"
   }
   ```

### Message Flow

```
Booking Service                    Payment Service
     │                                    │
     │─── publish ───────────────────────>│
     │  payment-initiation                │
     │                                    │─── consume
     │                                    │  process payment
     │                                    │
     │<─── publish ───────────────────────│
     │  payment-status                    │
     │─── consume                         │
     │  update booking                    │
```

## 🗄️ Database Schema
<img width="988" height="824" alt="Screenshot 2026-01-23 at 8 11 49 AM" src="https://github.com/user-attachments/assets/2452a005-00c9-4191-8f70-6a827fb4aa4a" />

### Core Entities

- **Movie** - Movie information
- **Theater** - Theater locations
- **Screen** - Screen details (rows, seats per row)
- **Show** - Show timings and pricing
- **Seat** - Seat inventory per show (status: AVAILABLE, LOCKED, BOOKED)
- **Booking** - Booking transactions (status: PENDING, CONFIRMED, CANCELLED)
- **BookingSeat** - Junction table (Booking ↔ Seat)

### Key Indexes

- `idx_seat_show_id` - Optimizes seat queries by show

## 🚀 How to Run

### Prerequisites

- Java 17+
- Maven 3.8+
- PostgreSQL 16+
- Redis 7+
- Kafka 3+
- Docker (optional)

### Step 1: Start Infrastructure

**Option A: Using Docker Compose**
```bash
docker-compose up -d
```
This starts PostgreSQL (port 5432), Redis, Zookeeper, and Kafka.

**Option B: Manual Setup**
```bash
# Start PostgreSQL
createdb moviebooking
# Or: psql -U postgres -c "CREATE DATABASE moviebooking;"

# Start Redis
redis-server

# Start Kafka
# Follow Kafka setup instructions
```

### Step 2: Start Services (in order)

**Terminal 1: Eureka Server**
```bash
cd eureka-server
mvn spring-boot:run
# Access: http://localhost:8761
```

**Terminal 2: User Service**
```bash
cd user-service
mvn spring-boot:run
# Port: 8081
```

**Terminal 3: Booking Service**
```bash
cd booking-service
mvn spring-boot:run
# Port: 8082
```

**Terminal 4: Payment Service**
```bash
cd payment-service
mvn spring-boot:run
# Port: 8084
```

**Terminal 5: Admin Service**
```bash
cd admin-service
mvn spring-boot:run
# Port: 8083
```

**Terminal 6: API Gateway**
```bash
cd api-gateway
mvn spring-boot:run
# Port: 8080
```

### Database (PostgreSQL)

- **URL:** `jdbc:postgresql://localhost:5432/moviebooking`
- **User / Password:** `postgres` / `postgres` (override via `DB_USERNAME`, `DB_PASSWORD`)
- **Flyway:** Migrations run on startup from `booking-service/src/main/resources/db/migration/`
  - **V1** – schema (movies, theaters, screens, shows, seats, bookings, booking_seats)
  - **V2** – test data (4 movies, 2 theaters, 4 screens, 8 shows, 312 seats, 2 bookings)
- **Dialect:** `PostgreSQLDialect`; **JPA `ddl-auto`:** `validate` (schema from Flyway only)

### Step 3: Verify Services

1. Check Eureka Dashboard: http://localhost:8761
   - All services should be registered

2. Test API Gateway: http://localhost:8080
   - Routes should forward to respective services

## 📡 API Endpoints

### Base URL: `http://localhost:8080/api/v1`

### 1. Get Seat Availability
```http
GET /bookings/availability?showId=1
```

**Response:**
```json
{
  "showId": 1,
  "movieId": 1,
  "movieTitle": "The Dark Knight",
  "theaterId": 1,
  "theaterName": "PVR Cinemas",
  "screenName": "Screen 1",
  "totalSeats": 150,
  "seatStatusMap": {
    "A1": "AVAILABLE",
    "A2": "BOOKED",
    "B5": "LOCKED"
  }
}
```

### 2. Create Booking
```http
POST /bookings
Content-Type: application/json

{
  "showId": 1,
  "seatNumbers": ["A1", "A2"],
  "userId": 123
}
```

**Response:**
```json
{
  "bookingId": 1,
  "bookingReference": "BK1234567890",
  "showId": 1,
  "totalAmount": 1000.00,
  "status": "PENDING",
  "seatNumbers": ["A1", "A2"],
  "numberOfSeats": 2
}
```

### 3. Initialize Payment
```http
POST /bookings/payment/initiate
Content-Type: application/json

{
  "bookingId": 1,
  "paymentMethod": "CREDIT_CARD",
  "paymentToken": "tok_test123456789"
}
```

**Response:**
```
"Payment initialization request published for booking: 1"
```

**Note:** Payment is processed asynchronously via Kafka. Booking status is updated automatically when payment completes.

## 🔧 Configuration

### Environment Variables

```bash
# Database (PostgreSQL)
DB_USERNAME=postgres
DB_PASSWORD=postgres

# Redis
REDIS_HOST=localhost
REDIS_PORT=6379

# Kafka
KAFKA_BOOTSTRAP_SERVERS=localhost:9092

# Eureka
EUREKA_SERVER_URL=http://localhost:8761/eureka/
```

### Service Ports

- API Gateway: 8080
- User Service: 8081
- Booking Service: 8082
- Admin Service: 8083
- Payment Service: 8084
- Eureka Server: 8761

## 🧪 Testing the Flow

### 1. Get Seat Availability
```bash
curl "http://localhost:8080/api/v1/bookings/availability?showId=1"
```

### 2. Create Booking
```bash
curl -X POST http://localhost:8080/api/v1/bookings \
  -H "Content-Type: application/json" \
  -d '{
    "showId": 1,
    "seatNumbers": ["A1", "A2"],
    "userId": 123
  }'
```

### 3. Initialize Payment
```bash
curl -X POST http://localhost:8080/api/v1/bookings/payment/initiate \
  -H "Content-Type: application/json" \
  -d '{
    "bookingId": 1,
    "paymentMethod": "CREDIT_CARD",
    "paymentToken": "tok_test123456789"
  }'
```

### 4. Check Booking Status
The booking status will be automatically updated via Kafka when payment service processes the payment.

## 🛠️ Technology Stack

- **Java 17**
- **Spring Boot 3.2.0**
- **Spring Cloud Gateway** - API Gateway
- **Spring Cloud Netflix Eureka** - Service Discovery
- **Spring Kafka** - Message Queue
- **Spring Data JPA** - Database Access
- **PostgreSQL** - Primary Database
- **Redis** - Distributed Locking
- **Flyway** - Database Migrations
- **Maven** - Build Tool
- **Lombok** - Boilerplate Reduction

## 📁 Project Structure

```
movie-booking-project/
├── api-gateway/              # API Gateway service
├── booking-service/          # Booking service (main)
│   ├── service/
│   │   ├── helper/          # Helper methods
│   │   └── ...
│   └── ...
├── user-service/             # User management
├── admin-service/            # Admin operations
├── payment-service/          # Payment processing
├── eureka-server/            # Service discovery
├── sql/                      # SQL test data
├── md-document/              # Documentation
└── pom.xml                   # Parent POM
```

## 🔍 How Current Code Works

### Booking Creation Flow

1. **Client Request** → API Gateway → Booking Service
2. **Validate Show** → Check if show exists and is active
3. **Find Seats** → Query database for requested seats
4. **Acquire Redis Locks** → Lock each seat in Redis (distributed lock)
5. **Database Lock** → Pessimistic lock on seats in database
6. **Mark Seats LOCKED** → Update seat status in database
7. **Create Booking** → Save booking with PENDING status
8. **Associate Seats** → Link seats to booking
9. **Return Response** → Booking reference to client

### Payment Processing Flow

1. **Client Request** → API Gateway → Booking Service
2. **Validate Booking** → Check booking exists and is PENDING
3. **Publish to Kafka** → Send payment request to `payment-initiation` topic
4. **Payment Service Consumes** → Processes payment (mock)
5. **Publish Status** → Send result to `payment-status` topic
6. **Booking Service Consumes** → Updates booking status
   - **SUCCESS** → CONFIRMED, seats → BOOKED, release Redis locks
   - **FAILED** → CANCELLED, seats → AVAILABLE, release Redis locks

### Error Handling

- **Redis Lock Failure** → Release all acquired locks, throw exception
- **Database Lock Failure** → Release Redis locks, throw exception
- **Payment Failure** → Booking marked as CANCELLED, seats released
- **Any Exception** → Automatic rollback via `@Transactional`

## 🎯 Key Features

- ✅ **Microservices Architecture** - Modular, scalable design
- ✅ **Service Discovery** - Eureka for dynamic service registration
- ✅ **Load Balancing** - Automatic load distribution
- ✅ **Distributed Locking** - Redis for cross-instance concurrency
- ✅ **Async Payment Processing** - Kafka-based event-driven
- ✅ **Database Migrations** - Flyway for schema management
- ✅ **Real-time Seat Status** - No caching for accuracy

## 📝 Notes

- Payment processing is **asynchronous** via Kafka
- All booking operations are **transactional** for data integrity
- Services are **stateless** for horizontal scaling


