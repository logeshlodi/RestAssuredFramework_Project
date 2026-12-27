package io.github.logeshlodi.apiframework.service;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;

import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.payments.PaymentsApplication;

import io.restassured.http.ContentType;

/**
 * Module 12d: the same service on a real PostgreSQL in Docker, via Testcontainers.
 *
 * <p>H2 is fast but is not your production database: constraint behaviour, SQL dialect
 * and data types differ. Testcontainers starts a throw-away Postgres container, Spring
 * points the datasource at it, and the container is removed after the run.
 *
 * <p>Group {@code containers} (needs Docker): excluded from the default build, run with
 * {@code ./mvnw verify -Pcontainers}. CI runs it in a Linux-only job.
 */
@Test(groups = "containers")
@SpringBootTest(classes = PaymentsApplication.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class PaymentsPostgresIT extends AbstractTestNGSpringContextTests {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource
    static void postgresProperties(DynamicPropertyRegistry registry) {
        // Runs before the Spring context starts; the container starts once per JVM.
        if (!POSTGRES.isRunning()) {
            POSTGRES.start();
        }
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @LocalServerPort
    private int port;

    @Autowired
    private JdbcTemplate jdbc;

    @Test(groups = "containers", description = "The payment row lands in a real PostgreSQL database")
    public void persistsToPostgres() {
        String id = given().baseUri("http://localhost").port(port).contentType(ContentType.JSON)
                .header("Idempotency-Key", UUID.randomUUID().toString())
                .body(TestCards.paymentJson("M-PG", 99_900, "GBP", TestCards.VISA))
                .post("/api/payments").then().statusCode(201).extract().path("id");

        String database = jdbc.queryForObject("select version()", String.class);
        Long amount = jdbc.queryForObject("select amount_minor from payments where id = ?", Long.class, id);

        org.testng.Assert.assertTrue(database.startsWith("PostgreSQL 17"), database);
        assertEquals(amount, Long.valueOf(99_900L));
    }

    @Test(groups = "containers", description = "The unique constraint on idempotency_key is enforced by Postgres itself")
    public void idempotencyKeyIsUniqueInTheDatabase() {
        String key = "pg-" + UUID.randomUUID();
        given().baseUri("http://localhost").port(port).contentType(ContentType.JSON).header("Idempotency-Key", key)
                .body(TestCards.paymentJson("M-PG", 100, "INR", TestCards.VISA))
                .post("/api/payments").then().statusCode(201);

        org.testng.Assert.expectThrows(org.springframework.dao.DataIntegrityViolationException.class, () -> jdbc.update(
                "insert into payments (id, idempotency_key, merchant_id, amount_minor, currency, masked_pan, status, response_code, created_at)"
                        + " values ('pay_dup', ?, 'M-PG', 1, 'INR', 'x', 'AUTHORISED', '00', now())", key));
    }
}
