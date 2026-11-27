package com.gameops.common.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Security configuration properties externalized via environment or Kubernetes ConfigMap/Secrets.
 */
@ConfigurationProperties(prefix = "gameops.security")
public class GameOpsSecurityProperties {

    private String jwtSecret;
    private String jwkSetUri;
    private String issuer = "gameops";
    private List<String> corsAllowedOrigins = List.of("http://localhost:8080", "http://localhost:3000");

    public String getJwtSecret() {
        return jwtSecret;
    }

    public void setJwtSecret(String jwtSecret) {
        this.jwtSecret = jwtSecret;
    }

    public String getJwkSetUri() {
        return jwkSetUri;
    }

    public void setJwkSetUri(String jwkSetUri) {
        this.jwkSetUri = jwkSetUri;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public List<String> getCorsAllowedOrigins() {
        return corsAllowedOrigins;
    }

    public void setCorsAllowedOrigins(List<String> corsAllowedOrigins) {
        this.corsAllowedOrigins = corsAllowedOrigins;
    }
}
