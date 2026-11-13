package com.harbourhill.holidays.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "suppliers")
public class SupplierProperties {

    private Roomvista roomvista = new Roomvista();
    private StayLink staylink = new StayLink();
    private DriveAway driveaway = new DriveAway();

    @Data
    public static class Roomvista {
        private String baseUrl;
        private String apiKey;
        private int timeoutSeconds = 10;
    }

    @Data
    public static class StayLink {
        private String baseUrl;
        private String partnerId;
        private String queueName;
    }

    @Data
    public static class DriveAway {
        private String baseUrl;
        private String accountNumber;
    }
}
