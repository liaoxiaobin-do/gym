package com.gym;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "app.demo.enabled=true",
                "app.demo.password=Gym@123456",
                "spring.datasource.url=jdbc:h2:mem:gymhttp;MODE=MySQL;DATABASE_TO_LOWER=TRUE;LOCK_TIMEOUT=15000;DB_CLOSE_DELAY=-1"
        }
)
@ActiveProfiles("test")
class HttpFlowIntegrationTest {

    @Autowired
    private Environment environment;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullHttpFlowCoversLoginRbacBookingRefreshAndLogout() throws Exception {
        String baseUrl = "http://localhost:" + environment.getProperty("local.server.port");
        SessionClient admin = new SessionClient();
        SessionClient member = new SessionClient();

        HttpResponse<String> adminLogin = admin.post(baseUrl + "/api/auth/login",
                "{\"username\":\"admin\",\"password\":\"Gym@123456\"}", null);
        assertThat(adminLogin.statusCode()).isEqualTo(200);
        JsonNode adminLoginJson = objectMapper.readTree(adminLogin.body());
        assertThat(adminLoginJson.path("code").asInt()).isZero();
        String adminToken = adminLoginJson.path("data").path("accessToken").asText();
        assertThat(adminToken).isNotBlank();

        HttpResponse<String> usersResponse = admin.get(baseUrl + "/api/admin/users", adminToken);
        assertThat(usersResponse.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(usersResponse.body()).path("data").size()).isGreaterThanOrEqualTo(3);

        HttpResponse<String> memberLogin = member.post(baseUrl + "/api/auth/login",
                "{\"username\":\"member01\",\"password\":\"Gym@123456\"}", null);
        assertThat(memberLogin.statusCode()).isEqualTo(200);
        JsonNode memberLoginJson = objectMapper.readTree(memberLogin.body());
        String memberToken = memberLoginJson.path("data").path("accessToken").asText();
        assertThat(memberLoginJson.path("data").path("user").path("roles").toString()).contains("MEMBER");

        HttpResponse<String> forbidden = member.get(baseUrl + "/api/admin/users", memberToken);
        assertThat(forbidden.statusCode()).isEqualTo(403);
        assertThat(objectMapper.readTree(forbidden.body()).path("code").asInt()).isEqualTo(40300);

        HttpResponse<String> schedulesResponse = member.get(baseUrl + "/api/schedules", memberToken);
        assertThat(schedulesResponse.statusCode()).isEqualTo(200);
        JsonNode schedules = objectMapper.readTree(schedulesResponse.body()).path("data");
        assertThat(schedules.size()).isGreaterThan(0);
        long scheduleId = schedules.get(0).path("id").asLong();

        HttpResponse<String> bookingResponse = member.post(
                baseUrl + "/api/schedules/" + scheduleId + "/book", null, memberToken);
        assertThat(bookingResponse.statusCode()).isEqualTo(200);
        JsonNode booking = objectMapper.readTree(bookingResponse.body()).path("data");
        assertThat(booking.path("status").asText()).isEqualTo("CONFIRMED");

        HttpResponse<String> duplicate = member.post(
                baseUrl + "/api/schedules/" + scheduleId + "/book", null, memberToken);
        assertThat(duplicate.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(duplicate.body()).path("data").path("bookingId").asLong())
                .isEqualTo(booking.path("bookingId").asLong());

        HttpResponse<String> myBookings = member.get(baseUrl + "/api/my/bookings", memberToken);
        assertThat(myBookings.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(myBookings.body()).path("data").size()).isEqualTo(1);

        HttpResponse<String> refreshed = member.post(baseUrl + "/api/auth/refresh", null, null);
        assertThat(refreshed.statusCode()).isEqualTo(200);
        String newToken = objectMapper.readTree(refreshed.body()).path("data").path("accessToken").asText();
        assertThat(newToken).isNotBlank().isNotEqualTo(memberToken);

        HttpResponse<String> logout = member.post(baseUrl + "/api/auth/logout", null, null);
        assertThat(logout.statusCode()).isEqualTo(200);

        HttpResponse<String> refreshAfterLogout = member.post(baseUrl + "/api/auth/refresh", null, null);
        assertThat(refreshAfterLogout.statusCode()).isEqualTo(401);
    }

    private final class SessionClient {
        private final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        private final HttpClient client = HttpClient.newBuilder()
                .cookieHandler(cookieManager)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        HttpResponse<String> get(String url, String token) throws Exception {
            return send(requestBuilder(url, token).GET().build());
        }

        HttpResponse<String> post(String url, String body, String token) throws Exception {
            HttpRequest.Builder builder = requestBuilder(url, token)
                    .header("Content-Type", "application/json");
            HttpRequest.BodyPublisher publisher = body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8);
            return send(builder.POST(publisher).build());
        }

        private HttpRequest.Builder requestBuilder(String url, String token) {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(java.time.Duration.ofSeconds(10));
            if (token != null) {
                builder.header("Authorization", "Bearer " + token);
            }
            return builder;
        }

        private HttpResponse<String> send(HttpRequest request) throws Exception {
            return client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        }
    }
}
