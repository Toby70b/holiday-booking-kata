package com.harbourhill.holidays;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.path.json.JsonPath;
import io.restassured.path.json.config.JsonPathConfig;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;

import static io.restassured.RestAssured.given;
import static io.restassured.config.JsonConfig.jsonConfig;
import static org.awaitility.Awaitility.await;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.SQS;

/**
 * Black-box base for journey tests: the application is driven only over HTTP and the StayLink SQS queue,
 * with suppliers simulated by the same WireMock mappings used by docker compose.
 */
@SpringBootTest(classes = HolidaysBookingApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class JourneyTestBase {

    protected static final String STAYLINK_QUEUE = "staylink-booking-updates";

    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
            .withDatabaseName("holidays")
            .withUsername("holidays")
            .withPassword("holidays");

    static final LocalStackContainer LOCALSTACK = new LocalStackContainer(DockerImageName.parse("localstack/localstack:3.8"))
            .withServices(SQS);

    static final GenericContainer<?> SUPPLIERS = new GenericContainer<>(DockerImageName.parse("wiremock/wiremock:3.13.1"))
            .withExposedPorts(8080)
            .withCopyFileToContainer(MountableFile.forHostPath("wiremock/mappings"), "/home/wiremock/mappings")
            .waitingFor(Wait.forHttp("/__admin/health").forStatusCode(200));

    private static SqsClient sqsClient;
    private static String queueUrl;

    static {
        POSTGRES.start();
        LOCALSTACK.start();
        SUPPLIERS.start();
        sqsClient = SqsClient.builder()
                .endpointOverride(LOCALSTACK.getEndpointOverride(SQS))
                .region(Region.of(LOCALSTACK.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(LOCALSTACK.getAccessKey(), LOCALSTACK.getSecretKey())))
                .build();
        queueUrl = sqsClient.createQueue(b -> b.queueName(STAYLINK_QUEUE)).queueUrl();
        RestAssured.config = RestAssured.config()
                .jsonConfig(jsonConfig().numberReturnType(JsonPathConfig.NumberReturnType.BIG_DECIMAL));
    }

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.cloud.aws.sqs.endpoint", () -> LOCALSTACK.getEndpointOverride(SQS).toString());
        registry.add("spring.cloud.aws.region.static", LOCALSTACK::getRegion);
        registry.add("spring.cloud.aws.credentials.access-key", LOCALSTACK::getAccessKey);
        registry.add("spring.cloud.aws.credentials.secret-key", LOCALSTACK::getSecretKey);
        registry.add("suppliers.roomvista.base-url", () -> suppliersUrl() + "/roomvista/v2");
        registry.add("suppliers.staylink.base-url", () -> suppliersUrl() + "/staylink/api/v1");
        registry.add("suppliers.driveaway.base-url", () -> suppliersUrl() + "/driveaway/api");
    }

    @LocalServerPort
    int port;

    @BeforeEach
    void pointRestAssuredAtApp() {
        RestAssured.port = port;
    }

    protected static String suppliersUrl() {
        return "http://" + SUPPLIERS.getHost() + ":" + SUPPLIERS.getMappedPort(8080);
    }

    // ---- hotels ----------------------------------------------------------------------------------------------

    protected static final String QUAYSIDE_BRISTOL = "RV1001";
    protected static final String GRAND_PALACE_EDINBURGH = "RV1099";
    protected static final String OLD_MILL_KESWICK = "RV1050";
    protected static final String MIRAMAR_MALAGA = "SLK-AGP-0042";
    protected static final String CASA_AZUL_LISBON = "SLK-LIS-0107";

    protected long hotelId(String supplierHotelCode) {
        List<Map<String, Object>> hotels = given().get("/api/hotels").then().statusCode(200)
                .extract().jsonPath().getList("$");
        return hotels.stream()
                .filter(h -> supplierHotelCode.equals(h.get("supplierHotelCode")))
                .map(h -> ((Number) h.get("id")).longValue())
                .findFirst()
                .orElseThrow();
    }

    // ---- customers and members ---------------------------------------------------------------------------------

    protected record TestCustomer(long id, String email) {
    }

    protected TestCustomer newCustomer() {
        String email = "guest-" + UUID.randomUUID().toString().substring(0, 8) + "@example.com";
        long id = json().body(Map.of("firstName", "Alex", "lastName", "Morgan", "email", email))
                .post("/api/customers")
                .then().statusCode(201)
                .extract().jsonPath().getLong("id");
        return new TestCustomer(id, email);
    }

    protected TestCustomer newMember() {
        TestCustomer customer = newCustomer();
        json().body(Map.of("email", customer.email())).post("/api/loyalty/members").then().statusCode(201);
        return customer;
    }

    protected void givePoints(TestCustomer member, int points) {
        json().body(Map.of("points", points, "reason", "Test set-up", "agent", "test"))
                .post("/api/loyalty/members/{email}/adjustments", member.email())
                .then().statusCode(200);
    }

    protected int pointsBalance(TestCustomer member) {
        return given().get("/api/loyalty/members/{email}", member.email())
                .then().statusCode(200)
                .extract().jsonPath().getInt("pointsBalance");
    }

    // ---- bookings ----------------------------------------------------------------------------------------------

    protected Map<String, Object> hotelBooking(TestCustomer customer, String hotelCode, LocalDate checkIn, int nights) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("customerId", customer.id());
        body.put("hotelId", hotelId(hotelCode));
        body.put("checkInDate", checkIn.toString());
        body.put("checkOutDate", checkIn.plusDays(nights).toString());
        body.put("guests", 2);
        return body;
    }

    protected Response book(Map<String, Object> body) {
        return json().body(body).post("/api/bookings");
    }

    protected String bookOk(Map<String, Object> body) {
        return book(body).then().statusCode(200).extract().jsonPath().getString("bookingReference");
    }

    protected JsonPath booking(String reference) {
        return given().get("/api/bookings/{ref}", reference).then().statusCode(200).extract().jsonPath();
    }

    protected Response cancel(String reference) {
        return json().body(Map.of("reason", "Change of plans")).post("/api/bookings/{ref}/cancel", reference);
    }

    protected List<Map<String, Object>> refundsFor(String reference) {
        return given().get("/api/finance/refunds/booking/{ref}", reference)
                .then().statusCode(200).extract().jsonPath().getList("$");
    }

    protected List<Map<String, Object>> historyFor(String reference) {
        return given().get("/api/bookings/{ref}/history", reference)
                .then().statusCode(200).extract().jsonPath().getList("$");
    }

    protected void createDiscountCode(Map<String, Object> overrides) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("discountType", "PERCENTAGE");
        body.put("amount", 10);
        body.put("validFrom", LocalDate.now().minusDays(30).toString());
        body.put("validTo", LocalDate.now().plusDays(30).toString());
        body.put("createdBy", "marketing");
        body.putAll(overrides);
        json().body(body).post("/api/admin/discount-codes").then().statusCode(201);
    }

    protected static String uniqueCode(String prefix) {
        return prefix + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }

    protected static BigDecimal money(Object value) {
        return new BigDecimal(String.valueOf(value));
    }

    protected static RequestSpecification json() {
        return given().contentType(ContentType.JSON);
    }

    // ---- StayLink queue ----------------------------------------------------------------------------------------

    protected void sendStayLinkMessage(String messageType, String clientReference, String supplierReference, String reason) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("messageType", messageType);
        message.put("clientReference", clientReference);
        message.put("supplierReference", supplierReference);
        message.put("reason", reason);
        message.put("timestamp", Instant.now().toString());
        sendRawStayLinkMessage(toJson(message));
    }

    protected void sendRawStayLinkMessage(String body) {
        sqsClient.sendMessage(b -> b.queueUrl(queueUrl).messageBody(body));
    }

    protected static void eventually(Callable<Boolean> condition) {
        await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(250)).until(condition);
    }

    private static String toJson(Map<String, Object> map) {
        StringBuilder sb = new StringBuilder("{");
        map.forEach((k, v) -> {
            if (sb.length() > 1) {
                sb.append(',');
            }
            sb.append('"').append(k).append("\":");
            sb.append(v == null ? "null" : "\"" + v + "\"");
        });
        return sb.append('}').toString();
    }

    // ---- supplier stubs ----------------------------------------------------------------------------------------

    protected int supplierRequestCount(String method, String urlPattern) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("method", method, "urlPattern", urlPattern))
                .post(suppliersUrl() + "/__admin/requests/count")
                .then().statusCode(200)
                .extract().jsonPath().getInt("count");
    }

    protected int supplierRequestCountWithBody(String method, String url, String bodyContains) {
        return given().contentType(ContentType.JSON)
                .body(Map.of("method", method, "url", url,
                        "bodyPatterns", List.of(Map.of("contains", bodyContains))))
                .post(suppliersUrl() + "/__admin/requests/count")
                .then().statusCode(200)
                .extract().jsonPath().getInt("count");
    }
}
