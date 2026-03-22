package ua.telesens.o320.ai.t01.loadtest;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestTemplate;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@ActiveProfiles("test")
public abstract class LoadTestBase {

    @Container
    @ServiceConnection
    static final MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withInitScript("ddl.sql");

    @LocalServerPort
    protected int port;

    protected String baseUrl;
    protected RestTemplate restTemplate;

    @BeforeEach
    void setUpBase() {
        baseUrl = "http://localhost:" + port;
        restTemplate = new RestTemplate();
    }
}
