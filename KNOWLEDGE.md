# ChronoSync - Complete Project Knowledge Base

**Last Updated:** 2026-05-17  
**Project Status:** Domain Layer Complete (Java Focus)  
**Purpose:** Complete knowledge transfer document for continuation by another Claude instance

---

## 📋 Table of Contents

1. [Project Overview](#project-overview)
2. [Problem Statement](#problem-statement)
3. [Solution Architecture](#solution-architecture)
4. [Work Completed](#work-completed)
5. [File-by-File Explanation](#file-by-file-explanation)
6. [Design Decisions](#design-decisions)
7. [Next Steps](#next-steps)
8. [How to Continue](#how-to-continue)

---

## 1. Project Overview

### What is ChronoSync?

ChronoSync is a **decentralized time synchronization framework** for distributed microservices that provides **causal consistency** without requiring:
- Centralized coordination servers
- Specialized hardware (atomic clocks, GPS)
- Tight clock synchronization (NTP/PTP precision)

### Core Technology

**Hybrid Logical Clocks (HLC)** - Combines:
- Physical time (wall clock) - human-readable timestamps
- Logical counters - causality tracking
- Node IDs - total ordering

### Target Users

- Backend engineers building microservices
- Platform teams managing distributed systems
- Companies scaling from monolith to microservices
- Systems requiring causal consistency (e-commerce, finance, healthcare, IoT)

---

## 2. Problem Statement

### The Distributed Time Problem

**Scenario without ChronoSync:**
```
Service A (Clock: 10:00:00.001): User adds item to cart
Service B (Clock: 10:00:00.000): User removes item from cart [clock skew!]

Problem: Which event happened first? UNKNOWABLE with timestamps alone.
Result: Race conditions, undefined behavior, data corruption
```

**Root Causes:**
1. **Clock Drift** - Server clocks drift at different rates (up to 200ms/day)
2. **Network Delays** - Messages arrive out of order
3. **Distributed Nature** - No global time reference
4. **CAP Theorem** - Can't have perfect consistency AND availability

### Why Existing Solutions Fail

| Solution | Problem |
|----------|---------|
| **NTP/PTP** | Only ~1-10ms precision, no causality guarantees |
| **Google Spanner TrueTime** | Requires atomic clocks ($$$), not open source |
| **Centralized Timestamp Server** | Single point of failure, bottleneck |
| **Lamport Clocks** | No physical time, can't garbage collect |

### ChronoSync's Approach

Uses **Hybrid Logical Clocks (HLC)** which:
- Preserve happens-before relationships (causality)
- Stay close to physical time (within milliseconds)
- Work without central coordination
- Require no specialized hardware
- Provide total ordering of events

---

## 3. Solution Architecture

### High-Level Architecture

```
┌─────────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                        │
│  (REST API, gRPC Services, CLI)                             │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                    APPLICATION LAYER                         │
│  (Use Cases, DTOs, Application Services)                    │
└─────────────────────────────────────────────────────────────┘
                              ↓
┌─────────────────────────────────────────────────────────────┐
│                      DOMAIN LAYER ✅ COMPLETE                │
│  (Entities, Value Objects, Domain Services)                 │
│  NO FRAMEWORK DEPENDENCIES - PURE JAVA                      │
└─────────────────────────────────────────────────────────────┘
                              ↑
┌─────────────────────────────────────────────────────────────┐
│                  INFRASTRUCTURE LAYER                        │
│  (RocksDB, gRPC, SWIM Gossip, Prometheus)                  │
└─────────────────────────────────────────────────────────────┘
```

### Clean Architecture Principles

**Dependency Rule:** Dependencies point INWARD only
- Presentation → Application → Domain
- Infrastructure → Domain
- Domain has ZERO dependencies

**Benefits:**
- Domain logic testable without infrastructure
- Easy to swap implementations (RocksDB → Cassandra)
- Framework-agnostic core
- Clear separation of concerns

### Key Components

1. **Hybrid Logical Clock (HLC)**
   - Generates causally ordered timestamps
   - Thread-safe, lock-free implementation
   - Sub-millisecond performance

2. **Event Store**
   - Append-only log of events
   - Ordered by HLC timestamps
   - Supports time-travel queries

3. **Gossip Protocol (SWIM)**
   - Peer-to-peer clock synchronization
   - Self-healing membership
   - O(log n) convergence time

4. **Transaction Coordinator**
   - Saga pattern for distributed transactions
   - HLC-based ordering
   - Automatic compensation on failure

---

## 4. Work Completed

### Git Repository Structure Created

```
chronosync/
├── .github/
│   └── workflows/
│       └── ci.yml                    # GitHub Actions CI/CD
├── java/                             # PRIMARY FOCUS - Java implementation
│   ├── chronosync-domain/            ✅ COMPLETE
│   ├── chronosync-application/       ⏳ Planned
│   ├── chronosync-infrastructure/    ⏳ Planned
│   ├── chronosync-presentation/      ⏳ Planned
│   ├── chronosync-spring-boot-starter/ ⏳ Planned
│   ├── build.gradle                  ✅ Created
│   ├── settings.gradle               ✅ Created
│   ├── ARCHITECTURE.md               ✅ Complete guide
│   └── ROADMAP.md                    ✅ Implementation plan
├── python/                           ⏸️ Paused (basic HLC only)
├── go/                               ⏸️ Paused (basic HLC only)
├── docs/                             ⏳ To be filled
├── examples/                         ⏳ To be created
├── scripts/
│   └── build-all.sh                  ✅ Created
├── .gitignore                        ✅ Created
├── LICENSE                           ✅ Apache 2.0
├── README.md                         ✅ Created
├── CONTRIBUTING.md                   ✅ Created
├── GITHUB_SETUP.md                   ✅ Created
└── PROJECT_SUMMARY.md                ✅ Created
```

### Java Domain Layer - COMPLETE ✅

**11 Core Classes Implemented:**

#### Value Objects (5)
1. `HLCTimestamp.java` - Core timestamp with causal ordering
2. `NodeId.java` - UUID v4 node identifier with validation
3. `EventId.java` - Unique event identifier
4. `EventMetadata.java` - Correlation IDs, tracing data
5. `EventPayload.java` - Strategy pattern interface for event data

#### Entities (1)
6. `Event.java` - Aggregate root for events

#### Enums (1)
7. `EventType.java` - Type-safe event categories

#### Domain Services (1)
8. `ClockService.java` - Interface for HLC operations

#### Repository Ports (1)
9. `EventRepository.java` - Interface for event persistence

#### Domain Events (2)
10. `DomainEvent.java` - Base class for domain events
11. `ClockUpdated.java` - Concrete domain event

#### Exceptions (1)
12. `ChronoSyncException.java` - Exception hierarchy with error codes

### Academic Work - PARTIAL ✅

**Completed Sections:**
- Abstract & Introduction
- Background & Related Work
- Formal Model & Definitions
- 5 Major Theorems with Proofs:
  1. Clock Condition Preservation
  2. Bounded Logical Counter
  3. HLC Proximity to Physical Time
  4. Gossip Convergence
  5. Conflict-Free Merge (CRDT Property)
- Architecture & Algorithms
- Implementation Details
- Evaluation Setup (partial)

**Still Needed:**
- Sections 8-11 (Comparison, Case Studies, Related Work, Conclusion)
- LaTeX formatting
- Figures and diagrams

### Go-to-Market Strategy - OUTLINED ✅

**3-Phase Plan:**
- Phase 1: Developer Adoption (Months 1-6)
- Phase 2: Enterprise Pilot (Months 7-12)
- Phase 3: Ecosystem Integration (Year 2)

**Business Model:**
- Open Source (Apache 2.0)
- Enterprise Support
- Managed Cloud Service
- Consulting & Training

---

## 5. File-by-File Explanation

### Domain Layer Files (Critical - Read These!)

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/model/HLCTimestamp.java`

**Purpose:** Core data structure representing a Hybrid Logical Clock timestamp

**Key Concepts:**
```java
public final class HLCTimestamp implements Comparable<HLCTimestamp> {
  private final long physical;      // Milliseconds since epoch
  private final int logical;        // Counter for same physical time
  private final String nodeId;      // Globally unique node ID
```

**Why it exists:**
- Events need timestamps for ordering
- Physical time alone isn't enough (clock drift)
- Need both physical + logical for causality

**How it works:**
```
Event A: HLC{physical=1000, logical=0, nodeId="node-1"}
Event B: HLC{physical=1000, logical=1, nodeId="node-1"}

Comparison: A < B (same physical, but logical counter increased)
Result: A happened before B (causal ordering preserved)
```

**Key Methods:**
- `compareTo()` - Orders timestamps (physical → logical → nodeId)
- `happenedBefore()` - Checks causal relationship
- `isConcurrentWith()` - Detects concurrent events
- `toBytes()` - Serialization for network/storage

**Design Patterns:**
- Value Object (immutable, equality by value)
- Comparable (natural ordering)

**SOLID:**
- Single Responsibility: Only manages timestamp logic
- Open/Closed: Can't be extended (final class)
- Liskov Substitution: Properly implements Comparable

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/model/NodeId.java`

**Purpose:** Value object for node identification

**Why separate from String?**
- Validation: Must be UUID v4 format
- Type Safety: Can't accidentally use random string as NodeId
- Domain Concept: NodeId has meaning in our domain

**Key Features:**
```java
public static NodeId of(String value) {
  // Validates UUID v4 format with regex
  // Throws IllegalArgumentException if invalid
}

public static NodeId generate() {
  // Creates new random UUID v4
}
```

**Usage:**
```java
// ✅ GOOD
NodeId nodeId = NodeId.generate();
NodeId parsed = NodeId.of("550e8400-e29b-41d4-a716-446655440000");

// ❌ BAD (won't compile - type safety!)
NodeId nodeId = "some-random-string";
```

**Design Patterns:**
- Value Object
- Factory Method (static constructors)
- Validation Object

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/model/Event.java`

**Purpose:** Aggregate root representing a single event in the system

**Why it's an Aggregate Root:**
- Has unique identity (EventId)
- Controls access to internal state
- Maintains invariants
- Publishes domain events

**Key Structure:**
```java
public final class Event {
  private final EventId id;                    // Identity
  private final HLCTimestamp timestamp;        // When it happened
  private final EventType type;                // What kind of event
  private final EventPayload payload;          // Event data
  private final EventMetadata metadata;        // Tracing info
  private final List<DomainEvent> domainEvents; // Side effects
```

**Usage Example:**
```java
Event event = Event.builder()
    .id(EventId.generate())
    .timestamp(hlc.now())
    .type(EventType.DOMAIN_EVENT)
    .payload(EventPayload.SimplePayload.of(Map.of(
        "action", "OrderCreated",
        "orderId", "ORD-123",
        "amount", 99.99
    )))
    .metadata(EventMetadata.builder()
        .correlationId("trace-abc-123")
        .sourceNode(nodeId)
        .tag("service", "order-service")
        .build())
    .build();

// Event can publish domain events
event.addDomainEvent(new EventRecorded(nodeId, event.getTimestamp()));

// Later, pull events for publishing
List<DomainEvent> events = event.pullDomainEvents();
eventPublisher.publishAll(events);
```

**Design Patterns:**
- Aggregate Root (DDD)
- Builder Pattern (construction)
- Domain Events (side effects)

**SOLID:**
- Single Responsibility: Manages single event
- Open/Closed: Can add new event types without modifying
- Dependency Inversion: Depends on interfaces (EventPayload)

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/model/EventMetadata.java`

**Purpose:** Tracking information for distributed tracing and debugging

**Why it exists:**
- **Correlation ID**: Track request across services
- **Causation ID**: Track command that caused this event
- **Source Node**: Which node generated this event
- **Tags**: Custom key-value pairs for filtering

**Usage Example:**
```java
// Request comes in with correlation ID from HTTP header
String correlationId = request.getHeader("X-Correlation-ID");

EventMetadata metadata = EventMetadata.builder()
    .correlationId(correlationId)
    .causationId(previousEventId)  // This event caused by previous
    .sourceNode(nodeId)
    .tag("user-id", "user-123")
    .tag("tenant", "acme-corp")
    .tag("region", "us-east-1")
    .build();
```

**Real-World Scenario:**
```
User Request → API Gateway (generates correlation ID: "req-abc")
  → Order Service (creates OrderCreated event, correlation: "req-abc")
    → Payment Service (creates PaymentProcessed event, correlation: "req-abc")
      → Inventory Service (creates InventoryReserved event, correlation: "req-abc")

All events have same correlation ID → can trace entire flow
```

**Design Patterns:**
- Value Object (immutable)
- Builder Pattern
- Optional Pattern (for nullable fields)

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/model/EventPayload.java`

**Purpose:** Interface for event data with different implementations

**Why an interface?**
- Different events have different data structures
- Strategy pattern: swap implementations
- Type safety: payload validates itself

**Interface Design:**
```java
public interface EventPayload {
  Map<String, Object> getData();     // Get raw data
  void validate();                    // Check if valid
  String getSchemaVersion();          // For versioning
}
```

**Simple Implementation:**
```java
EventPayload payload = EventPayload.SimplePayload.of(Map.of(
    "productId", "PROD-123",
    "quantity", 5,
    "price", 29.99
));
```

**Custom Implementation Example:**
```java
public class OrderCreatedPayload implements EventPayload {
    private final String orderId;
    private final List<LineItem> items;
    private final BigDecimal total;
    
    @Override
    public Map<String, Object> getData() {
        return Map.of(
            "orderId", orderId,
            "items", items,
            "total", total
        );
    }
    
    @Override
    public void validate() {
        if (items.isEmpty()) {
            throw new IllegalStateException("Order must have items");
        }
        if (total.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Total must be positive");
        }
    }
}
```

**Design Patterns:**
- Strategy Pattern
- Interface Segregation
- Self-Validation

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/service/ClockService.java`

**Purpose:** Domain service interface for HLC operations

**Why a domain service?**
- Clock operations don't naturally belong to any entity
- Stateful behavior (current timestamp)
- Need different implementations (real vs. test)

**Interface Methods:**
```java
public interface ClockService {
  HLCTimestamp now();                    // Generate new timestamp
  HLCTimestamp update(HLCTimestamp);     // Sync with remote
  HLCTimestamp getCurrentTimestamp();    // Peek without advancing
  NodeId getNodeId();                    // Get node identity
  boolean isWithinBounds(...);           // Check clock drift
  void reset(HLCTimestamp);              // Manual reset (dangerous!)
}
```

**Usage:**
```java
// Application code depends on interface
public class RecordEventUseCase {
    private final ClockService clock;  // Interface, not implementation
    
    public Event recordEvent(EventData data) {
        HLCTimestamp ts = clock.now();  // Get causal timestamp
        return Event.builder()
            .timestamp(ts)
            .payload(data)
            .build();
    }
}

// Infrastructure provides implementation
ClockService clock = new HybridLogicalClock(nodeId);
```

**Design Patterns:**
- Domain Service
- Dependency Inversion (interface in domain, impl in infrastructure)

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/repository/EventRepository.java`

**Purpose:** Port (interface) for event persistence

**Why an interface?**
- Domain doesn't care HOW events are stored (RocksDB? PostgreSQL? Memory?)
- Dependency Inversion: domain defines contract, infrastructure implements
- Easy to test: use in-memory implementation for tests

**Interface Methods:**
```java
public interface EventRepository {
  Event save(Event event);
  Optional<Event> findById(EventId id);
  List<Event> findAllOrderedByTimestamp();
  List<Event> findByTimestampRange(HLCTimestamp start, HLCTimestamp end);
  List<Event> findEventsAfter(HLCTimestamp timestamp, int limit);
  long count();
  long deleteEventsBefore(HLCTimestamp timestamp);
  boolean exists(EventId id);
}
```

**Real Implementation (Infrastructure Layer):**
```java
public class RocksDBEventRepository implements EventRepository {
    private final RocksDB db;
    
    @Override
    public Event save(Event event) {
        byte[] key = event.getId().getValue().getBytes();
        byte[] value = serialize(event);
        db.put(key, value);
        return event;
    }
    
    @Override
    public List<Event> findAllOrderedByTimestamp() {
        // Query RocksDB, deserialize, sort by HLC
    }
}
```

**Test Implementation:**
```java
public class InMemoryEventRepository implements EventRepository {
    private final Map<EventId, Event> events = new ConcurrentHashMap<>();
    
    @Override
    public Event save(Event event) {
        events.put(event.getId(), event);
        return event;
    }
}
```

**Design Patterns:**
- Repository Pattern
- Ports & Adapters (Hexagonal Architecture)
- Dependency Inversion

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/event/DomainEvent.java`

**Purpose:** Base class for all domain events

**What are Domain Events?**
- Things that happened in the past
- Published after state changes
- Other parts of system can react to them
- Enable loose coupling

**Why use them?**
```java
// WITHOUT Domain Events (tight coupling)
public class OrderService {
    public void createOrder(Order order) {
        orderRepository.save(order);
        emailService.sendConfirmation(order);     // Coupled!
        inventoryService.reserveItems(order);     // Coupled!
        analyticsService.trackOrder(order);       // Coupled!
    }
}

// WITH Domain Events (loose coupling)
public class OrderService {
    public void createOrder(Order order) {
        orderRepository.save(order);
        eventPublisher.publish(new OrderCreated(order));  // Fire and forget
    }
}

// Listeners can be anywhere
@EventListener
public class EmailService {
    public void handle(OrderCreated event) {
        sendConfirmation(event.getOrder());
    }
}
```

**Base Class:**
```java
public abstract class DomainEvent {
  private final String eventId;           // Unique event ID
  private final HLCTimestamp hlcTimestamp; // When it happened
  private final Instant occurredAt;       // Physical timestamp
  private final NodeId sourceNode;        // Which node published it
  
  public abstract String getEventType();  // Subclasses define
}
```

**Design Patterns:**
- Domain Events (DDD)
- Observer Pattern
- Template Method (abstract getEventType())

---

#### `java/chronosync-domain/src/main/java/io/chronosync/domain/exception/ChronoSyncException.java`

**Purpose:** Base exception for all domain exceptions

**Exception Hierarchy:**
```
ChronoSyncException (base)
  ├── ClockDriftException
  ├── CausalityViolation
  ├── InvalidTimestampException
  ├── EventNotFoundException
  └── ... more specific exceptions
```

**Error Codes:**
```java
public enum ErrorCode {
    GENERAL_ERROR("CS-000"),
    CLOCK_DRIFT("CS-001"),           // Clock too far off
    CAUSALITY_VIOLATION("CS-002"),    // Event breaks happens-before
    INVALID_TIMESTAMP("CS-003"),      // Malformed timestamp
    EVENT_NOT_FOUND("CS-004"),        // Event doesn't exist
    PERSISTENCE_ERROR("CS-005"),      // Database error
    NETWORK_ERROR("CS-006"),          // gRPC failure
    CONFLICT_DETECTED("CS-007"),      // Concurrent events
    VALIDATION_ERROR("CS-008");       // Invalid input
}
```

**Usage:**
```java
if (timestamp.getPhysical() < 0) {
    throw new ChronoSyncException(
        ErrorCode.INVALID_TIMESTAMP,
        "Physical time cannot be negative: " + timestamp
    );
}
```

**Why error codes?**
- Machine-readable errors
- Consistent error handling
- Easy to document
- Can map to HTTP status codes

---

### Configuration Files

#### `java/build.gradle`

**Purpose:** Root Gradle build configuration for all Java modules

**Key Sections:**

1. **Plugins:**
```gradle
plugins {
    id 'java-library'          // Java compilation
    id 'maven-publish'         // Publish to Maven Central
    id 'signing'               // GPG signing for Maven
    id 'jacoco'                // Code coverage
    id 'com.diffplug.spotless' // Code formatting
}
```

2. **Version Management:**
```gradle
ext {
    javaVersion = JavaVersion.VERSION_21     // Modern Java
    grpcVersion = '1.60.0'                   // gRPC
    rocksdbVersion = '8.9.1'                 // Database
    junitVersion = '5.10.1'                  // Testing
}
```

3. **Subproject Configuration:**
```gradle
subprojects {
    apply plugin: 'java-library'
    
    dependencies {
        implementation "org.slf4j:slf4j-api"     // All modules get logging
        testImplementation "org.junit.jupiter"    // All modules get JUnit 5
    }
}
```

4. **Code Quality:**
```gradle
spotless {
    java {
        googleJavaFormat('1.19.1')  // Google style formatting
        removeUnusedImports()
        trimTrailingWhitespace()
        endWithNewline()
    }
}
```

**Why these choices?**
- Java 21: Latest LTS with virtual threads
- Gradle: Better than Maven for multi-module projects
- Spotless: Automatic code formatting (no arguments!)
- JaCoCo: Code coverage tracking

---

#### `java/settings.gradle`

**Purpose:** Defines which modules are part of the build

```gradle
rootProject.name = 'chronosync'

include 'chronosync-domain'              // ✅ Implemented
include 'chronosync-grpc'                // ⏳ Next
include 'chronosync-gossip'              // ⏳ Next
include 'chronosync-storage'             // ⏳ Next
include 'chronosync-coordinator'         // ⏳ Next
include 'chronosync-spring-boot-starter' // ⏳ Next
include 'chronosync-benchmark'           // ⏳ Last
```

**Why multi-module?**
- Enforce layer boundaries
- Independent versioning
- Faster builds (only changed modules)
- Clear dependency graph

---

### Documentation Files

#### `java/ARCHITECTURE.md`

**Purpose:** Complete architecture guide (300+ lines)

**Contents:**
1. Clean Architecture explanation
2. Layer-by-layer breakdown
3. All 15+ design patterns with examples
4. SOLID principles with code
5. Module dependencies
6. Thread safety strategies
7. Complete class inventory

**Critical for understanding:** Read this to understand WHY classes are structured this way

---

#### `java/ROADMAP.md`

**Purpose:** Implementation plan for remaining work

**Contents:**
1. What's complete (domain layer)
2. What's next (infrastructure, application, presentation)
3. Phase-by-phase breakdown
4. Code examples for each phase
5. Testing strategy
6. Timeline (10-15 days)

**Critical for continuation:** Read this to know what to build next

---

## 6. Design Decisions

### Why Clean Architecture?

**Alternative:** Traditional layered architecture
```
Controller → Service → Repository → Database
```

**Problem with traditional:**
- Business logic mixed with framework code
- Hard to test without database
- Framework changes break everything
- Tight coupling to infrastructure

**Clean Architecture Solution:**
```
Domain (pure business logic, no dependencies)
  ↑
Application (use cases, orchestration)
  ↑
Infrastructure (frameworks, databases)
```

**Benefits:**
- Domain logic testable in isolation
- Easy to swap frameworks
- Business rules protected
- Clear boundaries

---

### Why Domain-Driven Design (DDD)?

**Alternative:** Anemic domain model (getters/setters, no behavior)

**Problem with anemic:**
```java
// Anemic - just data
public class Event {
    private String id;
    private long timestamp;
    
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    // All logic in service classes
}
```

**DDD Solution - Rich domain:**
```java
// Rich - data + behavior
public class Event {
    private final EventId id;
    private final HLCTimestamp timestamp;
    
    public boolean happenedBefore(Event other) {
        return timestamp.happenedBefore(other.timestamp);
    }
    
    public void addDomainEvent(DomainEvent event) {
        // Business logic lives here
    }
}
```

**Benefits:**
- Business rules in one place
- Self-validating objects
- Ubiquitous language
- Domain experts can read code

---

### Why Value Objects over Primitives?

**Alternative:** Use String for NodeId, long for timestamps

**Problem:**
```java
// Primitive obsession
public void processEvent(String nodeId, long timestamp) {
    // Can pass wrong values
    processEvent("not-a-uuid", -999999);  // Compiles but wrong!
}
```

**Value Object Solution:**
```java
// Type safety
public void processEvent(NodeId nodeId, HLCTimestamp timestamp) {
    // Can't pass invalid values
    // Won't compile: processEvent("string", 123);
}
```

**Benefits:**
- Type safety (can't mix up parameters)
- Validation in one place
- Self-documenting code
- Encapsulation

---

### Why Immutability?

**Alternative:** Mutable objects

**Problem with mutation:**
```java
// Mutable - dangerous!
public class HLCTimestamp {
    private long physical;
    
    public void setPhysical(long physical) {
        this.physical = physical;  // Can break invariants!
    }
}

// Thread 1
timestamp.setPhysical(1000);

// Thread 2 (simultaneously)
timestamp.setPhysical(2000);

// Result: UNDEFINED! Race condition!
```

**Immutable Solution:**
```java
// Immutable - safe!
public final class HLCTimestamp {
    private final long physical;  // Can't change after construction
    
    public HLCTimestamp withPhysical(long physical) {
        return new HLCTimestamp(physical, this.logical, this.nodeId);
    }
}
```

**Benefits:**
- Thread-safe by default
- No defensive copying
- Cacheable
- Easier to reason about

---

### Why Interface Segregation?

**Alternative:** Fat interfaces

**Problem:**
```java
// Fat interface - clients depend on methods they don't use
public interface EventRepository {
    Event save(Event event);
    void delete(EventId id);
    Optional<Event> findById(EventId id);
    void reindex();           // Only admin needs this
    void vacuum();            // Only admin needs this
    void backup(String path); // Only admin needs this
}

// Normal service forced to depend on admin methods
public class EventService {
    private final EventRepository repo;  // Has unnecessary methods
}
```

**ISP Solution:**
```java
// Segregated interfaces
public interface ReadableEventRepository {
    Optional<Event> findById(EventId id);
    List<Event> findAll();
}

public interface WritableEventRepository {
    Event save(Event event);
    void delete(EventId id);
}

public interface AdminEventRepository {
    void reindex();
    void vacuum();
    void backup(String path);
}

// Clients only depend on what they need
public class EventService {
    private final ReadableEventRepository readRepo;
    private final WritableEventRepository writeRepo;
}
```

---

### Why Repository Pattern?

**Alternative:** Direct database access

**Problem:**
```java
// Service directly uses database
public class EventService {
    private final RocksDB db;  // Coupled to RocksDB!
    
    public Event saveEvent(Event event) {
        db.put(serialize(event));  // Business logic mixed with DB code
    }
}

// Can't test without real database
// Can't swap RocksDB for PostgreSQL
// Business logic polluted with infrastructure
```

**Repository Pattern Solution:**
```java
// Domain defines interface
public interface EventRepository {
    Event save(Event event);
}

// Infrastructure implements
public class RocksDBEventRepository implements EventRepository {
    private final RocksDB db;
    
    public Event save(Event event) {
        db.put(serialize(event));
        return event;
    }
}

// Service depends on interface
public class EventService {
    private final EventRepository repo;  // Interface, not implementation
    
    public Event saveEvent(Event event) {
        return repo.save(event);  // Clean, testable
    }
}

// Testing with in-memory implementation
EventRepository testRepo = new InMemoryEventRepository();
EventService service = new EventService(testRepo);
```

**Benefits:**
- Testable without database
- Easy to swap implementations
- Clean separation of concerns
- Business logic isolated

---

## 7. Next Steps

### Immediate Next Steps (Infrastructure Layer)

**Priority 1: Core Clock Implementation**
```java
// chronosync-infrastructure/src/main/java/.../clock/HybridLogicalClock.java
public class HybridLogicalClock implements ClockService {
    private final AtomicLong physical;
    private final AtomicInteger logical;
    private final NodeId nodeId;
    
    @Override
    public HLCTimestamp now() {
        // Lock-free CAS implementation
        long wallClock = System.currentTimeMillis();
        
        while (true) {
            long currentPt = physical.get();
            int currentL = logical.get();
            
            if (wallClock > currentPt) {
                if (physical.compareAndSet(currentPt, wallClock)) {
                    logical.set(0);
                    return new HLCTimestamp(wallClock, 0, nodeId.getValue());
                }
            } else {
                int newL = currentL + 1;
                if (logical.compareAndSet(currentL, newL)) {
                    return new HLCTimestamp(currentPt, newL, nodeId.getValue());
                }
            }
        }
    }
}
```

**Why this is next:**
- Most critical component
- Needed by everything else
- Tests can validate correctness
- Benchmark performance early

**Estimated time:** 1-2 days

---

**Priority 2: RocksDB Event Repository**
```java
// chronosync-infrastructure/.../persistence/RocksDBEventRepository.java
public class RocksDBEventRepository implements EventRepository {
    private final RocksDB db;
    private final ColumnFamilyHandle eventsColumnFamily;
    
    @Override
    public Event save(Event event) {
        byte[] key = createKey(event.getTimestamp());
        byte[] value = serialize(event);
        db.put(eventsColumnFamily, key, value);
        return event;
    }
    
    @Override
    public List<Event> findAllOrderedByTimestamp() {
        List<Event> events = new ArrayList<>();
        try (RocksIterator iterator = db.newIterator(eventsColumnFamily)) {
            iterator.seekToFirst();
            while (iterator.isValid()) {
                Event event = deserialize(iterator.value());
                events.add(event);
                iterator.next();
            }
        }
        return events;
    }
    
    private byte[] createKey(HLCTimestamp timestamp) {
        // Key format: [physical][logical][nodeId]
        // Ensures lexicographic ordering matches HLC ordering
        ByteBuffer buffer = ByteBuffer.allocate(28);
        buffer.putLong(timestamp.getPhysical());
        buffer.putInt(timestamp.getLogical());
        buffer.put(timestamp.getNodeId().getBytes());
        return buffer.array();
    }
}
```

**Why this is next:**
- Persistence is critical
- Enables testing with real data
- Performance can be benchmarked

**Estimated time:** 2-3 days

---

**Priority 3: gRPC Communication**

1. Define Protocol Buffers:
```protobuf
// chronosync.proto
syntax = "proto3";

package io.chronosync.grpc;

service ClockSyncService {
  rpc SyncClock(ClockSyncRequest) returns (ClockSyncResponse);
  rpc GetClusterTime(Empty) returns (HLCTimestampProto);
}

message HLCTimestampProto {
  int64 physical = 1;
  int32 logical = 2;
  string node_id = 3;
}

message ClockSyncRequest {
  HLCTimestampProto timestamp = 1;
  string source_node_id = 2;
}

message ClockSyncResponse {
  HLCTimestampProto updated_timestamp = 1;
  bool success = 2;
}
```

2. Implement Service:
```java
public class ClockSyncServiceImpl extends ClockSyncServiceGrpc.ClockSyncServiceImplBase {
    private final ClockService clockService;
    
    @Override
    public void syncClock(ClockSyncRequest request, 
                         StreamObserver<ClockSyncResponse> responseObserver) {
        HLCTimestamp remoteTs = fromProto(request.getTimestamp());
        HLCTimestamp newTs = clockService.update(remoteTs);
        
        ClockSyncResponse response = ClockSyncResponse.newBuilder()
            .setUpdatedTimestamp(toProto(newTs))
            .setSuccess(true)
            .build();
            
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
```

**Estimated time:** 2-3 days

---

### Medium-Term Goals (Application & Presentation)

**Week 2: Application Layer**
- Use Cases (GenerateTimestamp, RecordEvent, etc.)
- DTOs and Mappers
- Application Services
- Port interfaces

**Week 2-3: Presentation Layer**
- Spring Boot REST API
- Health endpoints
- Metrics endpoints
- OpenAPI documentation

**Week 3: Spring Boot Starter**
- Auto-configuration
- Properties
- Integration with Spring ecosystem

---

### Long-Term Goals

**Month 2:**
- SWIM Gossip Protocol
- Transaction Coordinator (Saga)
- Conflict Resolution

**Month 3:**
- Kubernetes Deployment
- Helm Charts
- Production Examples

**Month 4:**
- Performance Optimization
- Security Hardening
- Documentation Website

---

## 8. How to Continue This Project

### For Another Claude Instance

**Step 1: Read These Files First**
1. `KNOWLEDGE.md` (this file) - Complete overview
2. `java/ARCHITECTURE.md` - Design patterns and principles
3. `java/ROADMAP.md` - Implementation plan

**Step 2: Understand Current State**
- Domain layer: ✅ COMPLETE (11 classes)
- Infrastructure layer: ⏳ NEXT (start here)
- Application layer: ⏳ After infrastructure
- Presentation layer: ⏳ After application

**Step 3: Validate Understanding**

Ask yourself:
- What is HLC and why do we need it?
- What's the difference between Value Object and Entity?
- Why is the domain layer dependency-free?
- What design patterns are used and why?
- How does Clean Architecture benefit this project?

If you can't answer these, re-read Section 5 (File-by-File Explanation).

**Step 4: Start Implementing**

Begin with Priority 1 from Section 7 (Next Steps):
```java
// Create this file
chronosync-infrastructure/src/main/java/io/chronosync/infrastructure/clock/HybridLogicalClock.java

// Implement ClockService interface
public class HybridLogicalClock implements ClockService {
    // Use AtomicLong and AtomicInteger for thread-safety
    // Implement lock-free CAS algorithm
    // Publish ClockUpdated domain events
}
```

**Step 5: Follow SOLID Principles**

Every class you create should:
- [ ] Have Single Responsibility
- [ ] Be Open for Extension, Closed for Modification
- [ ] Follow Liskov Substitution (subtypes interchangeable)
- [ ] Use Interface Segregation (small, focused interfaces)
- [ ] Follow Dependency Inversion (depend on abstractions)

**Step 6: Write Tests First (TDD)**

Before implementing, write the test:
```java
class HybridLogicalClockTest {
    @Test
    void shouldGenerateMonotonicTimestamps() {
        ClockService clock = new HybridLogicalClock(NodeId.generate());
        
        HLCTimestamp ts1 = clock.now();
        HLCTimestamp ts2 = clock.now();
        
        assertTrue(ts1.happenedBefore(ts2));
    }
}
```

**Step 7: Document As You Go**

Add JavaDoc to every public class/method:
```java
/**
 * Hybrid Logical Clock implementation providing causally ordered timestamps.
 *
 * <p>This implementation uses lock-free compare-and-swap operations for
 * thread-safety without blocking. Supports millions of operations per second.
 *
 * <p><b>Thread Safety:</b> This class is thread-safe.
 * <p><b>Design Pattern:</b> Domain Service
 * <p><b>SOLID:</b> Single Responsibility, Dependency Inversion
 *
 * @author Your Name
 * @since 0.2.0
 */
public class HybridLogicalClock implements ClockService {
```

---

### Testing Your Understanding

**Quiz for Next Claude:**

1. What are the three components of an HLCTimestamp?
   - Answer: physical time, logical counter, node ID

2. Why can't we just use `long timestamp = System.currentTimeMillis()`?
   - Answer: Clock drift between servers means can't determine causal order

3. What's the difference between Event (entity) and HLCTimestamp (value object)?
   - Answer: Event has identity (EventId), HLCTimestamp has value equality

4. Why is ClockService an interface in the domain layer?
   - Answer: Dependency Inversion - domain defines contract, infrastructure implements

5. What design pattern does EventPayload use?
   - Answer: Strategy Pattern - different implementations for different event types

6. Why are all value objects immutable?
   - Answer: Thread safety, no defensive copying, cacheable, easier to reason about

7. What layer should depend on what? (Draw the arrows)
   ```
   Presentation → Application → Domain ← Infrastructure
   ```

8. Can the domain layer import Spring annotations?
   - Answer: NO! Domain has ZERO framework dependencies

9. What's the purpose of domain events?
   - Answer: Decouple components, enable event sourcing, publish side effects

10. Why Builder Pattern for Event?
    - Answer: Many optional parameters, fluent API, immutability

If you got < 8/10, re-read this document.

---

### Common Pitfalls to Avoid

**❌ DON'T:**
1. Add Spring annotations to domain classes
2. Use concrete classes in domain service signatures
3. Make value objects mutable
4. Skip writing tests
5. Couple domain to infrastructure
6. Use primitive types instead of value objects
7. Put business logic in service classes (use rich domain model)
8. Forget to validate in constructors
9. Use public setters (breaks immutability)
10. Violate layer dependencies

**✅ DO:**
1. Keep domain pure (no framework dependencies)
2. Use interfaces for dependencies
3. Make value objects final and immutable
4. Write tests first (TDD)
5. Maintain strict layer separation
6. Use value objects for domain concepts
7. Put behavior in entities/value objects
8. Validate in constructors/factory methods
9. Use builders for complex construction
10. Follow the dependency rule (inward only)

---

## 9. Project Metadata

### Repository Information

**GitHub:** (To be created)
**License:** Apache 2.0
**Language:** Java 21
**Build Tool:** Gradle 8.5
**Framework:** Spring Boot 3.x (for starter only)
**Database:** RocksDB (embedded)
**Communication:** gRPC
**Metrics:** Prometheus + OpenTelemetry

### Key Dependencies

```gradle
// Core
Java 21                    // Latest LTS

// Infrastructure  
gRPC 1.60.0               // Inter-service communication
RocksDB 8.9.1             // Embedded key-value store
Netty 4.1.104             // Async I/O for gRPC

// Testing
JUnit 5.10.1              // Unit testing
Mockito 5.x               // Mocking
JMH 1.37                  // Performance benchmarking

// Observability
SLF4J 2.0.9               // Logging facade
Micrometer 1.12.x         // Metrics
OpenTelemetry 1.x         // Distributed tracing

// Spring Boot (optional)
Spring Boot 3.2.x         // For starter module only
```

### Performance Targets

| Metric | Target |
|--------|--------|
| HLC generation | < 100ns per operation |
| Clock synchronization | < 1ms p99 |
| Event persistence | > 10K events/sec |
| Memory per node | < 100MB |
| Network overhead | < 1% bandwidth |

### Code Quality Standards

- **Test Coverage:** 80%+ (JaCoCo)
- **Code Style:** Google Java Style (enforced by Spotless)
- **Documentation:** JavaDoc on all public APIs
- **Complexity:** Max cyclomatic complexity 10
- **Dependencies:** Zero circular dependencies

---

## 10. Critical Concepts Explained

### Hybrid Logical Clocks (HLC) Deep Dive

**The Algorithm:**

```
On local event:
  wall_clock = System.currentTimeMillis()
  
  if wall_clock > physical:
    physical = wall_clock
    logical = 0
  else:
    logical = logical + 1
  
  return HLC(physical, logical, nodeId)

On receive message with HLC_remote:
  wall_clock = System.currentTimeMillis()
  max_physical = max(physical, HLC_remote.physical, wall_clock)
  
  if max_physical == physical AND max_physical == HLC_remote.physical:
    logical = max(logical, HLC_remote.logical) + 1
  else if max_physical == physical:
    logical = logical + 1
  else if max_physical == HLC_remote.physical:
    logical = HLC_remote.logical + 1
  else:
    logical = 0
  
  physical = max_physical
  return HLC(physical, logical, nodeId)
```

**Why This Works:**

1. **Physical time advances:** When wall clock moves forward, we use it
2. **Logical counter handles ties:** Same millisecond? Increment counter
3. **Remote sync:** Merge remote timestamp to maintain causality
4. **Total ordering:** physical → logical → nodeId breaks all ties

**Example Scenario:**

```
Node A (clock: 1000ms)          Node B (clock: 999ms, 1ms slow)
─────────────────────           ───────────────────────────────

Event 1: HLC{1000, 0, A}
                │
                │ send message
                ▼
                                Receive: remote=HLC{1000, 0, A}
                                Local wall: 999ms
                                max_physical = max(999, 1000, 999) = 1000
                                logical = 0 + 1 = 1
                                
                                Event 2: HLC{1000, 1, B}

Order: Event 1 < Event 2 (same physical, but B's logical is higher)
Causality preserved even though B's clock is slow!
```

---

### Clean Architecture Layers Explained

**Why These Layers?**

Traditional architecture:
```
Controller → Service → Repository → Database
  ↓           ↓           ↓
Spring    Business    Spring Data
         Logic
```
Problem: Business logic depends on Spring!

Clean Architecture:
```
Infrastructure (Spring, RocksDB)
        ↓ implements
Domain (Pure Java, Business Logic)
        ↑ uses
Application (Use Cases, Orchestration)
        ↑ uses
Presentation (REST API, gRPC)
```

**Dependency Rule:** All dependencies point INWARD

**Layer Responsibilities:**

1. **Domain Layer (Core)**
   - Business rules
   - Entities and value objects
   - Domain services
   - Repository interfaces
   - **Depends on:** NOTHING

2. **Application Layer (Orchestration)**
   - Use cases (user stories)
   - Application services
   - DTOs and mappers
   - **Depends on:** Domain

3. **Infrastructure Layer (Technical)**
   - Database implementations
   - gRPC clients/servers
   - Message queues
   - **Depends on:** Domain, Application

4. **Presentation Layer (UI)**
   - REST controllers
   - GraphQL resolvers
   - CLI commands
   - **Depends on:** Application

**Real Example:**

```java
// Domain Layer - Pure business logic
public interface EventRepository {
    Event save(Event event);
}

public class Event {
    public boolean happenedBefore(Event other) {
        return this.timestamp.happenedBefore(other.timestamp);
    }
}

// Application Layer - Use case
public class RecordEventUseCase {
    private final EventRepository repo;  // Domain interface
    
    public void execute(RecordEventCommand cmd) {
        Event event = Event.builder()
            .timestamp(clock.now())
            .payload(cmd.getPayload())
            .build();
        repo.save(event);
    }
}

// Infrastructure Layer - Technical implementation
public class RocksDBEventRepository implements EventRepository {
    private final RocksDB db;  // Framework-specific
    
    public Event save(Event event) {
        db.put(serialize(event));
        return event;
    }
}

// Presentation Layer - REST API
@RestController
public class EventController {
    private final RecordEventUseCase useCase;  // Application layer
    
    @PostMapping("/events")
    public ResponseEntity<Void> create(@RequestBody EventRequest req) {
        useCase.execute(req.toCommand());
        return ResponseEntity.ok().build();
    }
}
```

**Benefits:**

1. **Testability:** Domain tested without database/framework
2. **Flexibility:** Swap RocksDB for PostgreSQL without changing domain
3. **Maintainability:** Business rules in one place
4. **Framework Independence:** Can change from Spring to Quarkus easily

---

### SOLID Principles in Practice

#### Single Responsibility Principle (SRP)

**Each class has ONE reason to change**

```java
// ❌ BAD - Multiple responsibilities
public class EventService {
    public void saveEvent(Event event) {
        // Validate
        if (event == null) throw new IllegalArgumentException();
        
        // Serialize
        byte[] bytes = serialize(event);
        
        // Persist
        database.save(bytes);
        
        // Send notification
        emailService.send("Event created");
        
        // Log
        logger.info("Saved event");
    }
}

// ✅ GOOD - Single responsibility each
public class EventValidator {
    public void validate(Event event) {
        if (event == null) throw new IllegalArgumentException();
    }
}

public class EventSerializer {
    public byte[] serialize(Event event) {
        // ...
    }
}

public class EventRepository {
    public void save(Event event) {
        database.save(serialize(event));
    }
}

public class EventNotifier {
    public void notify(Event event) {
        emailService.send("Event created");
    }
}
```

#### Open/Closed Principle (OCP)

**Open for extension, closed for modification**

```java
// ❌ BAD - Must modify for new payload types
public class EventProcessor {
    public void process(Event event) {
        if (event.getType() == EventType.ORDER) {
            processOrder(event);
        } else if (event.getType() == EventType.PAYMENT) {
            processPayment(event);
        }
        // Add new type? Must modify this code!
    }
}

// ✅ GOOD - Strategy pattern, extend without modifying
public interface EventPayload {
    void process();
}

public class OrderPayload implements EventPayload {
    public void process() { /* order logic */ }
}

public class PaymentPayload implements EventPayload {
    public void process() { /* payment logic */ }
}

public class EventProcessor {
    public void process(Event event) {
        event.getPayload().process();  // Polymorphism!
    }
}
// Add new type? Just create new class implementing EventPayload
```

#### Liskov Substitution Principle (LSP)

**Subtypes must be substitutable for base types**

```java
// ✅ GOOD - ClockUpdated can be used anywhere DomainEvent is expected
public abstract class DomainEvent {
    public abstract String getEventType();
}

public class ClockUpdated extends DomainEvent {
    @Override
    public String getEventType() {
        return "ClockUpdated";  // Proper implementation
    }
}

// Usage
List<DomainEvent> events = new ArrayList<>();
events.add(new ClockUpdated(...));  // Works!

for (DomainEvent event : events) {
    String type = event.getEventType();  // Polymorphism works
}
```

#### Interface Segregation Principle (ISP)

**Clients shouldn't depend on methods they don't use**

```java
// ❌ BAD - Fat interface
public interface EventRepository {
    Event save(Event event);
    void delete(EventId id);
    Optional<Event> findById(EventId id);
    void reindex();        // Only admin needs
    void vacuum();         // Only admin needs
    void backup();         // Only admin needs
}

// EventService depends on ALL methods even though it only needs save/find
public class EventService {
    private final EventRepository repo;
}

// ✅ GOOD - Segregated interfaces
public interface EventReader {
    Optional<Event> findById(EventId id);
}

public interface EventWriter {
    Event save(Event event);
}

public interface EventAdmin {
    void reindex();
    void vacuum();
    void backup();
}

// Services only depend on what they need
public class EventService {
    private final EventReader reader;
    private final EventWriter writer;
    // No dependency on admin operations
}
```

#### Dependency Inversion Principle (DIP)

**Depend on abstractions, not concretions**

```java
// ❌ BAD - Depends on concrete class
public class RecordEventUseCase {
    private final RocksDBEventRepository repo;  // Concrete!
    
    public RecordEventUseCase() {
        this.repo = new RocksDBEventRepository();  // Tightly coupled!
    }
}

// ✅ GOOD - Depends on abstraction
public class RecordEventUseCase {
    private final EventRepository repo;  // Interface!
    
    public RecordEventUseCase(EventRepository repo) {
        this.repo = repo;  // Injected from outside
    }
}

// Can inject different implementations
EventRepository rocksRepo = new RocksDBEventRepository();
EventRepository memRepo = new InMemoryEventRepository();  // For testing
EventRepository postgresRepo = new PostgresEventRepository();  // Swap!

RecordEventUseCase useCase = new RecordEventUseCase(rocksRepo);
```

---

## 11. Glossary

**Aggregate Root:** Entity that controls access to a cluster of related objects

**Causal Consistency:** If event A caused event B, all nodes see A before B

**CRDT:** Conflict-free Replicated Data Type - data structures that converge

**Domain Event:** Something that happened in the past that domain experts care about

**Entity:** Object with unique identity (equality by ID, not value)

**Event Sourcing:** Store all changes as sequence of events

**HLC:** Hybrid Logical Clock - physical time + logical counter

**Immutable:** Cannot be modified after creation

**Port:** Interface defined by domain (Hexagonal Architecture)

**Adapter:** Implementation of port in infrastructure layer

**Repository:** Pattern for abstracting data persistence

**Saga:** Pattern for managing distributed transactions

**SOLID:** Single Responsibility, Open/Closed, Liskov Substitution, Interface Segregation, Dependency Inversion

**SWIM:** Scalable Weakly-consistent Infection-style Membership protocol (gossip)

**Value Object:** Object without identity (equality by value)

---

## 12. FAQ for Next Claude

**Q: Why didn't we implement all languages?**
A: Better to do ONE language PERFECTLY than many languages poorly. Java is enterprise-ready with Clean Architecture. Other languages can follow the same patterns later.

**Q: Why Java 21? Isn't that too new?**
A: Java 21 is LTS (Long-Term Support) and has virtual threads for high concurrency. Perfect for high-performance distributed systems.

**Q: Can I change the architecture?**
A: Only if you have a VERY good reason. The current architecture follows industry best practices. Any changes should maintain SOLID principles and Clean Architecture.

**Q: Why RocksDB instead of PostgreSQL?**
A: RocksDB is embedded (no separate server), optimized for write-heavy workloads (event sourcing), and has excellent performance. Can add PostgreSQL as alternative implementation later.

**Q: Should I add Spring annotations to domain classes?**
A: **ABSOLUTELY NOT!** The domain layer must have ZERO framework dependencies. This is non-negotiable.

**Q: How do I test domain logic?**
A: Pure JUnit tests, no mocking needed (domain has no dependencies). Example:
```java
@Test
void shouldCompareTwoTimestamps() {
    HLCTimestamp ts1 = new HLCTimestamp(1000, 0, "node1");
    HLCTimestamp ts2 = new HLCTimestamp(1001, 0, "node1");
    assertTrue(ts1.happenedBefore(ts2));
}
```

**Q: What if I find a better design pattern?**
A: Improve it! But maintain: SOLID principles, Clean Architecture, testability, documentation.

**Q: How do I add a new event type?**
A: 
1. Create new EventPayload implementation
2. Add to EventType enum
3. Create corresponding DomainEvent subclass
4. Write tests
5. Document in JavaDoc

**Q: Should I use Lombok?**
A: No. It hides complexity and makes debugging harder. Write builders manually - it's more explicit.

**Q: How do I handle errors?**
A: Use the exception hierarchy in `ChronoSyncException`. Add new exception types as needed. Always include error codes.

---

## 13. Success Criteria

**You'll know you've succeeded when:**

1. ✅ All tests pass (80%+ coverage)
2. ✅ Domain layer has zero framework dependencies
3. ✅ Can swap RocksDB for another database without changing domain
4. ✅ Can test business logic without infrastructure
5. ✅ All classes follow SOLID principles
6. ✅ JavaDoc on all public APIs
7. ✅ Performance benchmarks meet targets
8. ✅ Code passes Spotless formatting
9. ✅ No circular dependencies
10. ✅ Clean git history with meaningful commits

**Code Review Checklist:**

Before committing, ask:
- [ ] Does this class have a single responsibility?
- [ ] Are dependencies injected (not newed up)?
- [ ] Is this class testable in isolation?
- [ ] Are value objects immutable?
- [ ] Does this follow the dependency rule?
- [ ] Is there JavaDoc?
- [ ] Are there tests?
- [ ] Does it follow existing patterns?

---

## 14. Contact & Continuation

**If you're the next Claude continuing this project:**

1. Read this entire document (yes, all of it)
2. Review the domain layer code
3. Run the tests (when they exist)
4. Start with Priority 1 from Section 7
5. Follow TDD (Test-Driven Development)
6. Document as you go
7. Maintain the quality bar

**Important Files to Keep Updated:**
- This file (KNOWLEDGE.md)
- ROADMAP.md (track progress)
- ARCHITECTURE.md (document new patterns)

**Git Commit Messages:**
```
feat(infrastructure): implement HybridLogicalClock with lock-free CAS

- Thread-safe using AtomicLong and AtomicInteger
- Sub-100ns performance in benchmarks
- Publishes ClockUpdated domain events
- 95% test coverage

Closes #1
```

---

## 15. Final Notes

**This project is designed to be:**
- Production-ready (not a toy)
- Educational (learn Clean Architecture)
- Extensible (add features without breaking)
- Testable (TDD from the start)
- Documented (self-explanatory code)

**Core Values:**
1. **Simplicity** - Simple solutions to complex problems
2. **Quality** - No compromises on code quality
3. **Testability** - If it can't be tested, it's wrong
4. **Documentation** - Code is read more than written
5. **Pragmatism** - Perfect is the enemy of good

**Remember:**
- The domain layer is the heart - protect it
- SOLID principles are not optional
- Tests are documentation
- Clean Architecture is worth the effort
- Ask "why" before "how"

---

**Good luck! You have everything you need to continue this project successfully.**

**Last updated:** 2026-05-17  
**Version:** 1.0  
**Status:** Domain Layer Complete, Infrastructure Next

---

## Appendix A: Quick Reference

### Key Files

```
java/ARCHITECTURE.md          - Design patterns, SOLID principles
java/ROADMAP.md               - Implementation plan
java/chronosync-domain/       - Domain layer (COMPLETE)
```

### Quick Commands

```bash
# Build entire project
cd java && ./gradlew build

# Run tests
./gradlew test

# Format code
./gradlew spotlessApply

# Generate coverage report
./gradlew jacocoTestReport
```

### Key Concepts

- **HLC = Physical Time + Logical Counter + Node ID**
- **Clean Architecture = Domain → Application → Infrastructure**
- **SOLID = SRP, OCP, LSP, ISP, DIP**
- **DDD = Value Objects, Entities, Aggregates, Domain Services, Domain Events**
- **Repository Pattern = Abstract data access**
- **Ports & Adapters = Hexagonal Architecture**

---

**END OF KNOWLEDGE TRANSFER DOCUMENT**
