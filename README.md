# Harbour & Hill Holidays: booking platform

## Welcome, new developer

Welcome aboard! Harbour & Hill has been sending people on holiday from our office on Welsh Back in Bristol since
2018. We started out selling UK hotel stays, added Spain and Portugal a few years later, then car hire, and then
Harbour Rewards for our regulars. This service sits behind the website, the Customer Care screens, the Res Ops
tools and Finance's daily refund report, so almost everyone in the building depends on it one way or another.

You'll find the people here friendly and full of opinions. If you want to know how something is *supposed* to
work, ask the team who look after it; they'll be glad you asked. Tea round is at eleven.

## What you need

- JDK 21 or newer
- Docker (Docker Desktop is fine)

Maven isn't needed; use the wrapper (`./mvnw`, or `mvnw.cmd` on Windows).

## Running locally

Start PostgreSQL, the supplier stubs (WireMock) and LocalStack (SQS):

```bash
docker compose up -d
```

| Service    | Port | Notes                                                                    |
|------------|------|--------------------------------------------------------------------------|
| PostgreSQL | 5432 | database `holidays`, user/password `holidays`                            |
| WireMock   | 8089 | Roomvista, StayLink and DriveAway stubs from `wiremock/mappings`         |
| LocalStack | 4566 | SQS; the `staylink-booking-updates` queue is created on start-up         |

Then run the application (Flyway migrates the database on start-up):

```bash
./mvnw spring-boot:run
```

The API is on http://localhost:8080 (health check: http://localhost:8080/actuator/health).

To put a StayLink message on the queue by hand:

```bash
docker exec hh-localstack awslocal sqs send-message \
  --queue-url http://localhost:4566/000000000000/staylink-booking-updates \
  --message-body '{"messageType":"BOOKING_CONFIRMED","clientReference":"HHXXXXXX","supplierReference":"SLK-1"}'
```

Stop everything with:

```bash
docker compose down
```

## Tests

```bash
./mvnw verify
```

The tests start their own PostgreSQL, WireMock and LocalStack containers with Testcontainers, so Docker must be
running, but the compose stack does not need to be.
