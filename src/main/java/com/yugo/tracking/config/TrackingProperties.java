package com.yugo.tracking.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "yugo")
public class TrackingProperties {

    private Mqtt mqtt = new Mqtt();
    private Tracking tracking = new Tracking();

    @Data
    public static class Mqtt {
        private String brokerUrl = "tcp://localhost:1883";
        private String username = "";
        private String password = "";
        private String clientId = "yugo-tracking";
        private String topicPosition = "yugo/tracking/bus/+/position";
        private String topicHealth = "yugo/tracking/bus/+/health";
        private int qos = 1;
    }

    @Data
    public static class Tracking {
        private Dwell dwell = new Dwell();
        private int stalePositionMinutes = 10;
        private Baseline baseline = new Baseline();

        @Data
        public static class Dwell {
            private double radiusMeters = 20;
            private int minDwellSeconds = 15;
        }

        @Data
        public static class Baseline {
            private int minSamples = 10;
        }
    }

    // Convenience getters so service code compiles cleanly
    public Tracking.Dwell getDwell() {
        return tracking.getDwell();
    }

    public Tracking.Baseline getBaseline() {
        return tracking.getBaseline();
    }
}