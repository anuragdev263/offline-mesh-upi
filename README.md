# Offline Mesh UPI

A Java 17 and Spring Boot proof of concept exploring how UPI-style
payment instructions could be carried across intermittently connected
devices using a store-and-forward mesh networking model.

The project focuses on the backend foundations of an offline-first
payment workflow: device registration, packet creation and persistence,
gossip-based forwarding, duplicate-copy prevention, and hop-by-hop Time
To Live (TTL) handling. It also contains account and payment modules and
a cryptography component that are being integrated into the complete
payment lifecycle.

> **Project status:** Work in progress. The mesh packet and gossip
> workflow has been implemented and manually verified. End-to-end
> offline payment integration, replay protection, a user-facing
> dashboard, and comprehensive automated testing remain future work.
>
> **Important:** This is an educational prototype. It does not connect
> to NPCI, a bank, or the production UPI network. It does not currently
> use Bluetooth or Wi-Fi Direct hardware. Device-to-device propagation
> is simulated through REST API calls against a single Spring Boot
> application.

------------------------------------------------------------------------

## Table of contents

-   [Problem statement](#problem-statement)
-   [Project goals](#project-goals)
-   [Technology stack](#technology-stack)
-   [Architecture overview](#architecture-overview)
-   [Distributed-systems concepts](#distributed-systems-concepts)
-   [Core mechanisms](#core-mechanisms)
-   [Security design and current
    limitations](#security-design-and-current-limitations)
-   [Project structure](#project-structure)
-   [Getting started](#getting-started)
-   [Configuration](#configuration)
-   [API reference](#api-reference)
-   [Manual verification](#manual-verification)
-   [Challenges addressed](#challenges-addressed)
-   [Current implementation status](#current-implementation-status)
-   [Known limitations and future
    work](#known-limitations-and-future-work)
-   [Contributing](#contributing)
-   [Disclaimer](#disclaimer)

------------------------------------------------------------------------

## Problem statement

Conventional digital payment flows generally depend on network
connectivity to communicate with payment infrastructure and obtain
transaction processing or settlement. Connectivity can be unreliable in
remote areas, crowded venues, underground locations, or during network
outages.

This project explores a different transport model:

1.  A sender creates a payment instruction while connectivity is
    unavailable.
2.  The instruction is represented as a packet.
3.  Nearby devices can carry and forward packet copies.
4.  A packet may travel through multiple intermediate devices.
5.  A device with a suitable connection could eventually deliver the
    packet to a backend for processing.

The prototype concentrates on implementing and validating the
packet-routing foundation. It does not yet implement a complete
real-world offline UPI settlement network.

## Project goals

-   Model devices participating in a mesh-like network.
-   Track whether a device is online and available to participate.
-   Create and persist uniquely identified mesh packets.
-   Store packet copies against individual devices.
-   Forward packets using a gossip-style store-and-forward mechanism.
-   Prevent a device from storing the same packet more than once.
-   Decrease packet TTL at each forwarding hop and reject expired
    copies.
-   Provide account, payment, and cryptography modules as foundations
    for later integration.

## Technology stack

  -----------------------------------------------------------------------
  Technology                          Role
  ----------------------------------- -----------------------------------
  Java 17                             Application language

  Spring Boot 3.3.5                   Application framework and REST API

  Spring Web                          HTTP endpoints

  Spring Data JPA                     Persistence and repository
                                      abstraction

  Hibernate                           ORM and schema management

  H2 Database                         In-memory development database

  Maven                               Build and dependency management

  RSA and AES-GCM                     Cryptographic components in the
                                      crypto module

  HTML / CSS / JavaScript             Browser-based API testing through
                                      DevTools Console
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## Architecture overview

The current implementation is a **modular monolithic Spring Boot
application**. It models multiple mesh devices as database records and
simulates forwarding by invoking a REST endpoint. It is not yet a
deployment of independent networked peer processes.

### Current packet propagation flow

``` text
                 Packet creation request
                          |
                          v
                 MeshPacketController
                          |
                          v
                   MeshPacketService
                          |
              +-----------+-----------+
              |                       |
              v                       v
        MeshPacketRepository   MeshPacketCopyRepository
              |                       |
              v                       v
        mesh_packets          mesh_packet_copies
                                      |
                                      v
                              Originating device
                                      |
                                      | POST /api/mesh/gossip
                                      v
                                GossipService
                                      |
                         +------------+------------+
                         |                         |
                         v                         v
                  Duplicate check             TTL check
                         |                         |
                         +------------+------------+
                                      |
                                      v
                           Create target copy
                           with TTL - 1
                                      |
                                      v
                             Target device
```

### Main domain components

-   **MeshDevice:** Represents a participating device, including its
    device code, bridge designation, online state, and packet count.
-   **MeshPacket:** Represents the logical packet and its
    payment-related metadata, including a unique packet ID, sender,
    receiver, amount, payload, creation time, and initial TTL.
-   **MeshPacketCopy:** Represents one device's copy of a logical
    packet. Each copy has its own `ttlRemaining` value and received
    timestamp.
-   **GossipService:** Coordinates forwarding from a source device to a
    target device, enforcing online-device checks, duplicate detection,
    and TTL expiration.
-   **MeshPacketService:** Creates a packet and stores its initial copy
    on the selected online device.

------------------------------------------------------------------------

## Distributed-systems concepts

The project uses a small, testable model to demonstrate several
distributed-systems ideas.

### 1. Nodes and device identity

Each `MeshDevice` represents a node in the simulated network. A stable
`deviceCode` identifies a node, while its online state determines
whether it can participate in a forwarding operation.

A device may be designated as a bridge. The bridge concept is part of
the intended architecture; a production bridge-upload workflow is not
yet implemented.

### 2. Store-and-forward messaging

A packet is persisted on an originating device. When gossip is
triggered, the service creates a copy on the target device. The target
can then act as a source in a later forwarding operation.

This models store-and-forward behavior: a message can be retained by an
intermediate node and forwarded in a later hop rather than requiring a
direct end-to-end connection between sender and receiver.

### 3. Gossip-style propagation

The `/api/mesh/gossip` endpoint simulates a forwarding round between two
devices. Repeated calls can move a packet through a chain of devices.

The current version performs an explicitly requested source-to-target
transfer. It does not automatically discover nearby devices, broadcast
to peers, or run a background epidemic-gossip scheduler.

### 4. Duplicate suppression

A packet can arrive at a node through more than one route in a mesh
network. The service checks whether the target already has a copy of the
packet before inserting another one.

The database also enforces uniqueness for the `(packet_id, device_id)`
pair in `mesh_packet_copies`. This provides a persistence-level guard
against duplicate copies for the same packet and device.

This is **per-device packet-copy deduplication**. It is not yet a
complete end-to-end payment idempotency or replay-protection mechanism.

### 5. Time To Live (TTL)

TTL bounds how far a packet can propagate.

-   The original copy starts with the packet's configured TTL.
-   Each forwarded copy receives the source copy's remaining TTL minus
    one.
-   A copy with TTL `0` or less is not forwarded.

TTL is tracked on `MeshPacketCopy`, rather than mutating the shared
`MeshPacket`, so forwarding one copy does not change the TTL of copies
held by other devices.

The implemented and manually verified example is:

  Device          Remaining TTL
  ------------- ---------------
  `bridge-01`                 5
  `phone-01`                  4
  `phone-02`                  3

A separate expiration test set the `phone-02` copy's TTL to `0` and
verified that forwarding to another device returned `transferred: 0` and
`expiredSkipped: 1`.

### 6. Eventual delivery as a design goal

Store-and-forward routing is useful when nodes are not continuously
connected to one another or to the backend. A packet can remain stored
until a later forwarding opportunity occurs.

The current prototype demonstrates individual hops, not a complete
eventual-delivery guarantee. Persistent queues, retries, peer discovery,
connectivity-aware bridge upload, and failure recovery remain future
work.

------------------------------------------------------------------------

## Core mechanisms

### Packet creation and storage

`MeshPacketService`:

1.  Looks up the requested device.
2.  Rejects the request if the device does not exist or is offline.
3.  Validates the amount and TTL.
4.  Creates a `MeshPacket` with a generated packet ID.
5.  Persists the packet.
6.  Creates and persists the initial `MeshPacketCopy`.
7.  Updates the device's packet count.

The packet and its device copy are separate records: one logical packet
can have multiple copies across different devices.

### Gossip forwarding

`GossipService`:

1.  Resolves the source and target devices.
2.  Rejects forwarding to the same device.
3.  Requires both devices to be online.
4.  Loads copies held by the source.
5.  Skips copies whose remaining TTL is zero or less.
6.  Skips packets already stored on the target.
7.  Creates a target copy with `ttlRemaining - 1`.
8.  Updates the target's packet count.
9.  Returns transfer, duplicate, and expiration counts.

### Cryptography module

The project includes a cryptography service using RSA and AES-GCM
building blocks. The crypto test endpoint has been used to exercise the
cryptographic functionality.

At the current project stage, the packet-creation endpoint accepts an
`encryptedPayload` supplied by the caller. The complete payment flow
does **not yet automatically invoke the crypto service to encrypt a
payment instruction before packet creation**. The integration and
end-to-end security properties are future work.

------------------------------------------------------------------------

## Security design and current limitations

Security is essential when packets may be carried by intermediate
devices that should not be trusted with payment contents.

### Implemented foundations

-   **RSA and AES-GCM crypto component:** Cryptographic operations are
    implemented in the crypto module and have been exercised through the
    crypto test endpoint.
-   **Packet identity:** Each logical packet receives a generated
    UUID-style packet ID.
-   **Per-device uniqueness:** A database unique constraint prevents
    more than one copy of the same packet being stored for the same
    device.
-   **TTL enforcement:** Expired packet copies are rejected during
    forwarding, limiting propagation.
-   **Basic input checks:** Packet creation validates that the selected
    device exists and is online, the amount is positive, and TTL is
    positive.

### Security work still required

The current implementation should not be treated as production-secure.
In particular:

-   Payment creation is not yet wired end-to-end to encryption and
    packet propagation.
-   Replay protection and payment-level idempotency are not yet
    complete.
-   Sender authentication, authorization, key lifecycle management, and
    secure device identity need further implementation.
-   The application has not undergone a security audit or penetration
    test.
-   The current H2 database is in-memory and is intended for development
    and demonstration only.
-   The test payload used during packet-routing verification was a
    placeholder string, not a real encrypted payment instruction.

------------------------------------------------------------------------

## Project structure

The following tree reflects the application files currently implemented
and tracked in the repository.

``` text
offline-mesh-upi/
├── .gitignore
├── pom.xml
└── src/
    └── main/
        ├── java/
        │   └── com/
        │       └── anurag/
        │           └── offlinemesh/
        │               ├── OfflineMeshUpiApplication.java
        │               │
        │               ├── controller/
        │               │   ├── AccountController.java
        │               │   ├── CryptoController.java
        │               │   ├── GossipController.java
        │               │   ├── MeshController.java
        │               │   ├── MeshPacketController.java
        │               │   └── PaymentController.java
        │               │
        │               ├── crypto/
        │               │   └── CryptoService.java
        │               │
        │               ├── entity/
        │               │   ├── Account.java
        │               │   ├── MeshDevice.java
        │               │   ├── MeshPacket.java
        │               │   ├── MeshPacketCopy.java
        │               │   ├── PaymentTransaction.java
        │               │   └── TransactionStatus.java
        │               │
        │               ├── mesh/
        │               │   ├── GossipService.java
        │               │   └── MeshDeviceService.java
        │               │
        │               ├── repository/
        │               │   ├── AccountRepository.java
        │               │   ├── MeshDeviceRepository.java
        │               │   ├── MeshPacketCopyRepository.java
        │               │   ├── MeshPacketRepository.java
        │               │   └── TransactionRepository.java
        │               │
        │               ├── service/
        │               │   ├── AccountService.java
        │               │   ├── MeshPacketService.java
        │               │   └── PaymentService.java
        │               │
        │               └── resources/
        │                   └── application.properties
        │
        └── test/
            └── (automated tests to be added)
```

### Package responsibilities

  Package        Responsibility
  -------------- --------------------------------------------------
  `controller`   Exposes REST endpoints and handles HTTP requests
  `crypto`       Cryptographic operations
  `entity`       JPA domain entities and transaction status
  `mesh`         Device management and gossip forwarding logic
  `repository`   Database access through Spring Data JPA
  `service`      Account, packet, and payment business logic
  `resources`    Application configuration

------------------------------------------------------------------------

## Getting started

### Prerequisites

-   JDK 17
-   Maven 3.8+ (or a compatible Maven installation)
-   Git
-   An IDE such as IntelliJ IDEA (recommended, but optional)

Verify Java and Maven:

``` bash
java -version
mvn -version
```

### Clone the repository

``` bash
git clone https://github.com/anuragdev263/offline-mesh-upi.git
cd offline-mesh-upi
```

### Build the project

``` bash
mvn clean package
```

### Run the application

``` bash
mvn spring-boot:run
```

The application is configured to run at:

``` text
http://localhost:8083
```

Stop the application with `Ctrl+C` in the terminal.

------------------------------------------------------------------------

## Configuration

The main configuration file is:

``` text
src/main/resources/application.properties
```

Current development settings:

  --------------------------------------------------------------------------------------------------------------
  Property                             Current value                                     Purpose
  ------------------------------------ ------------------------------------------------- -----------------------
  `server.port`                        `8083`                                            HTTP server port

  `spring.datasource.url`              `jdbc:h2:mem:offline_mesh_db;DB_CLOSE_DELAY=-1`   In-memory H2 database

  `spring.datasource.username`         `sa`                                              H2 username

  `spring.jpa.hibernate.ddl-auto`      `update`                                          Updates the development
                                                                                         schema

  `spring.h2.console.enabled`          `true`                                            Enables H2 web console

  `spring.h2.console.path`             `/h2-console`                                     H2 console route

  `app.mesh.packet-ttl`                `5`                                               Configured default mesh
                                                                                         TTL

  `app.mesh.max-packet-age-seconds`    `86400`                                           Configured maximum
                                                                                         packet age

  `app.mesh.idempotency-ttl-seconds`   `86400`                                           Configured idempotency
                                                                                         retention setting
  --------------------------------------------------------------------------------------------------------------

### H2 console

Open:

``` text
http://localhost:8083/h2-console
```

Use:

``` text
JDBC URL: jdbc:h2:mem:offline_mesh_db;DB_CLOSE_DELAY=-1
User Name: sa
Password: (leave empty)
```

> **Data persistence note:** H2 is configured as an in-memory database.
> Data is not durable across application restarts. Recreate test devices
> and packets after restarting the application.

------------------------------------------------------------------------

## API reference

The following endpoints are implemented in the current application.

  -----------------------------------------------------------------------------------------
  Method                  Endpoint                                  Purpose
  ----------------------- ----------------------------------------- -----------------------
  `GET`                   `/api/accounts`                           Retrieve accounts

  `POST`                  `/api/accounts`                           Create an account

  `GET`                   `/api/accounts/{vpa}`                     Retrieve an account by
                                                                    VPA

  `GET`                   `/api/mesh/devices`                       List mesh devices

  `POST`                  `/api/mesh/devices`                       Register a mesh device

  `PUT`                   `/api/mesh/devices/{deviceCode}/status`   Update device online
                                                                    status

  `POST`                  `/api/mesh/packets`                       Create a packet and
                                                                    store its initial
                                                                    device copy

  `POST`                  `/api/mesh/gossip`                        Forward eligible packet
                                                                    copies from a source to
                                                                    a target

  `POST`                  `/api/crypto/test`                        Exercise the
                                                                    cryptography test
                                                                    functionality

  `POST`                  `/api/payments`                           Create a pending
                                                                    payment transaction

  `POST`                  `/api/payments/{reference}/settle`        Request settlement for
                                                                    a payment reference
  -----------------------------------------------------------------------------------------

### Example: register a device

``` http
POST /api/mesh/devices
Content-Type: application/json
```

``` json
{
  "deviceCode": "bridge-01",
  "deviceName": "Main Internet Bridge",
  "bridge": true
}
```

### Example: set a device online

``` http
PUT /api/mesh/devices/bridge-01/status
Content-Type: application/json
```

``` json
{
  "online": true
}
```

### Example: create a packet

``` http
POST /api/mesh/packets
Content-Type: application/json
```

``` json
{
  "senderVpa": "anurag@meshupi",
  "receiverVpa": "akshay@meshupi",
  "amount": 250,
  "encryptedPayload": "TEST_ONLY_PLACEHOLDER",
  "ttl": 5,
  "deviceCode": "bridge-01"
}
```

The `encryptedPayload` value above is a placeholder for demonstrating
packet storage. It must not be interpreted as encrypted payment data.

### Example: forward a packet

``` http
POST /api/mesh/gossip
Content-Type: application/json
```

``` json
{
  "source": "bridge-01",
  "target": "phone-01"
}
```

A successful response reports the number of packets transferred,
duplicates skipped, and expired copies skipped.

------------------------------------------------------------------------

## Manual verification

The mesh workflow has been manually tested using Chrome DevTools Console
and the H2 console.

### 1. Device registration and activation

Register devices such as:

-   `bridge-01`
-   `phone-01`
-   `phone-02`

Set each device's online status to `true`.

### 2. Packet creation

Create a packet on `bridge-01` with TTL `5`. Verify that the API returns
HTTP `201 Created` and a generated packet ID.

### 3. Gossip propagation

Forward the packet:

``` text
bridge-01 → phone-01
phone-01 → phone-02
```

Both forwarding operations should transfer one packet.

### 4. Duplicate prevention

Repeat a forwarding request from `bridge-01` to `phone-01`. The expected
behavior is:

-   `transferred: 0`
-   `duplicatesSkipped: 1`

### 5. TTL verification

Run the following SQL in H2:

``` sql
SELECT
    p.PACKET_ID,
    d.DEVICE_CODE,
    c.TTL_REMAINING,
    c.RECEIVED_AT
FROM MESH_PACKET_COPIES c
JOIN MESH_PACKETS p ON c.PACKET_ID = p.ID
JOIN MESH_DEVICES d ON c.DEVICE_ID = d.ID
ORDER BY c.ID;
```

Expected TTL progression:

  Device          TTL
  ------------- -----
  `bridge-01`       5
  `phone-01`        4
  `phone-02`        3

### 6. Expired packet rejection

For a controlled test, set the `phone-02` copy's TTL to zero:

``` sql
UPDATE MESH_PACKET_COPIES
SET TTL_REMAINING = 0
WHERE DEVICE_ID = (
    SELECT ID
    FROM MESH_DEVICES
    WHERE DEVICE_CODE = 'phone-02'
);
```

Register and activate another device, for example `phone-03`, then
attempt to gossip from `phone-02` to `phone-03`.

Expected response fields:

``` json
{
  "transferred": 0,
  "duplicatesSkipped": 0,
  "expiredSkipped": 1,
  "source": "phone-02",
  "target": "phone-03"
}
```

This test verifies that a packet copy at TTL zero is not forwarded.

------------------------------------------------------------------------

## Challenges addressed

  --------------------------------------------------------------------------
  Engineering challenge   Approach in this project   Current result
  ----------------------- -------------------------- -----------------------
  Representing multiple   `MeshDevice` entity and    Implemented
  participating devices   repository                 

  Giving each logical     Generated packet ID on     Implemented
  packet a stable         `MeshPacket`               
  identity                                           

  Tracking where a packet Separate `MeshPacketCopy`  Implemented
  has travelled           records per device         

  Preventing duplicate    Repository existence check Implemented and
  copies at a target      and unique                 manually tested
                          `(packet_id, device_id)`   
                          constraint                 

  Limiting packet         Per-copy `ttlRemaining`    Implemented and
  propagation             decremented on forwarding  verified in H2

  Rejecting stale         Skip copies with TTL       Implemented and
  propagation attempts    `<= 0`                     manually tested

  Keeping routing logic   Controller, service,       Implemented
  separate from HTTP      entity, and repository     
  handling                layers                     

  Protecting payment      RSA and AES-GCM crypto     Component implemented;
  contents                component                  payment integration
                                                     pending

  Completing a secure     Connect encryption, packet In progress
  offline payment         delivery, validation,      
  lifecycle               replay protection, and     
                          settlement                 
  --------------------------------------------------------------------------

------------------------------------------------------------------------

## Current implementation status

### Implemented and manually verified

-   [x] Spring Boot application setup
-   [x] Account entity, repository, service, and API
-   [x] Cryptography component and test endpoint
-   [x] Mesh device registration and status management
-   [x] Mesh packet entity and persistence
-   [x] Packet-copy persistence per device
-   [x] Packet creation REST endpoint
-   [x] Source-to-target gossip forwarding
-   [x] Duplicate-copy prevention
-   [x] Per-copy TTL tracking
-   [x] TTL decrement on each forwarding hop
-   [x] TTL-zero expiration rejection

### In progress / not yet complete

-   [ ] Integrate payment creation with encrypted mesh packet creation
-   [ ] Complete the end-to-end offline payment lifecycle
-   [ ] Validate payment settlement through the full mesh flow
-   [ ] Implement payment-level idempotency and replay protection
-   [ ] Add stronger sender/device authentication and authorization
-   [ ] Build a user-facing dashboard
-   [ ] Add automated unit, integration, and concurrency tests
-   [ ] Add durable database storage and production-oriented
    configuration
-   [ ] Implement real device-to-device transport and bridge upload

------------------------------------------------------------------------

## Known limitations and future work

This repository is a learning and engineering prototype. The following
distinctions are important:

1.  **No real Bluetooth or Wi-Fi Direct transport:** Device-to-device
    forwarding is triggered through REST calls. A mobile transport layer
    and peer discovery would be required for real device communication.
2.  **Single application process:** Devices are database-backed
    simulated nodes, not independently deployed distributed services.
3.  **In-memory database:** H2 data is lost on restart. A durable
    database and migration strategy are needed for persistent operation.
4.  **Payment integration is incomplete:** The packet workflow is
    implemented, but payment creation, encryption, propagation,
    validation, and settlement are not yet connected as one complete
    flow.
5.  **Replay protection is pending:** TTL and per-device duplicate-copy
    prevention do not, by themselves, provide payment-level replay
    protection.
6.  **No live UPI integration:** The prototype does not communicate with
    NPCI, banks, UPI switches, or real payment accounts.
7.  **Not production-ready:** Authentication, authorization, key
    management, auditability, fraud controls, operational monitoring,
    regulatory requirements, and security review would be necessary
    before any real financial use.

### Planned engineering roadmap

1.  Connect `PaymentService` to packet creation and the cryptography
    component.
2.  Define and validate a canonical payment instruction format.
3.  Add payment-level idempotency and replay protection.
4.  Complete and test the settlement lifecycle.
5.  Build a dashboard for device state, packet movement, and transaction
    status.
6.  Add automated tests for duplicate delivery, TTL expiration,
    tampering, and concurrent settlement.
7.  Replace the in-memory database and simulated transport with durable
    storage and a real device communication layer.

------------------------------------------------------------------------

## Contributing

Contributions, issues, and technical suggestions are welcome.

For substantial changes:

1.  Create a feature branch.
2.  Keep controller, service, repository, and entity responsibilities
    separated.
3.  Add tests for new behavior and regression cases.
4.  Document API or schema changes.
5.  Open a pull request describing the design and verification
    performed.

## Disclaimer

This project is intended for educational and research purposes only. It
is not affiliated with or endorsed by NPCI, any bank, or any UPI service
provider. It does not initiate, authorize, or settle real financial
transactions. Do not use real credentials, payment secrets, or
production financial data in this prototype.
