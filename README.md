# Token Allocation Engine

A doctor appointment scheduling system that manages token allocation with priority-based allocation, dynamic reallocation, and capacity management.

## Features

- Multi-source token support (EMERGENCY, PAID, FOLLOW_UP, ONLINE, WALK_IN)
- Priority-based token allocation with waiting time bonus
- Intelligent reallocation when slots are full
- Emergency token insertion with cascading shifts
- Auto-promotion from waitlist on cancellations
- Doctor delay handling with capacity reduction
- Concurrency control with optimistic locking

## Technology Stack

- Java 17
- Spring Boot 3.2.0
- Spring Data JPA with Hibernate
- H2 Database
- Maven

## Getting Started

### Build

```bash
mvn clean package -DskipTests
```

### Run

```bash
java -jar target/token-allocation-engine-1.0.0.jar
```

### Access API

Base URL: `http://localhost:8080/api`

## API Endpoints

- `POST /tokens` - Book token
- `POST /tokens/emergency` - Emergency insertion
- `POST /tokens/{id}/cancel` - Cancel token
- `POST /tokens/{id}/no-show` - Mark no-show
- `GET /tokens/{id}` - Get token details
- `GET /slots/{id}` - Get slot status
- `POST /slots/{id}/delay` - Record doctor delay

## Priority Model

| Source    | Weight |
| --------- | ------ |
| EMERGENCY | 100    |
| PAID      | 80     |
| FOLLOW_UP | 70     |
| ONLINE    | 50     |
| WALK_IN   | 40     |

Priority Score = Source Weight + Waiting Time Bonus (1 point per hour)

## Project Structure

```
src/main/java/com/assignmedoc/
├── TokenAllocationEngineApplication.java  (Main entry point)
├── controller/
│   └── TokenController.java              (7 REST endpoints)
├── service/
│   ├── TokenAllocationService.java       (Core business logic)
│   └── DataInitializationService.java    (Test data)
├── model/
│   ├── entity/
│   │   ├── Doctor.java
│   │   ├── TimeSlot.java
│   │   └── Token.java
│   └── enums/
│       ├── TokenSource.java
│       └── TokenStatus.java
├── repository/
│   ├── DoctorRepository.java
│   ├── TimeSlotRepository.java
│   └── TokenRepository.java
└── dto/
    ├── BookTokenRequest.java
    ├── EmergencyTokenRequest.java
    ├── TokenResponse.java
    └── SlotStatusResponse.java
```

## Test Data

- 3 Doctors: D1 (Sharma), D2 (Patel), D3 (Gupta)
- 9 Time Slots: 3 per doctor
- Capacities: 10, 8, 12 respectively

## Database

H2 Database (in-memory) - accessible at `http://localhost:8080/h2-console`

- URL: `jdbc:h2:mem:testdb`
- Username: `sa`
- Password: (leave blank)
