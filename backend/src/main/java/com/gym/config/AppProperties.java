package com.gym.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Data
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Security security = new Security();
    private Cors cors = new Cors();
    private Booking booking = new Booking();

    @Data
    public static class Security {
        private Jwt jwt = new Jwt();
        private Cookie cookie = new Cookie();
    }

    @Data
    public static class Jwt {
        private String issuer = "gym-booking-platform";
        private String secret;
        private Duration accessTokenTtl = Duration.ofMinutes(15);
        private Duration refreshTokenTtl = Duration.ofDays(7);
    }

    @Data
    public static class Cookie {
        private String refreshName = "gym_refresh";
        private boolean secure = false;
        private String sameSite = "Strict";
        private String path = "/api/auth";
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Data
    public static class Booking {
        private int maxWaitlistSize = 100;
    }
}
