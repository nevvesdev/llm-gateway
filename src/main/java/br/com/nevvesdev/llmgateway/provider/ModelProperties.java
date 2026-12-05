package br.com.nevvesdev.llmgateway.provider;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "gateway.models")
public record ModelProperties(
        @DefaultValue("gemini-3.5-flash-lite") String primary,
        @DefaultValue("gemini-3.5-flash") String fallback) {

    public ModelProperties {
        if (primary == null || primary.isBlank()) {
            throw new IllegalArgumentException("gateway.models.primary não pode ser vazio");
        }
        if (fallback == null || fallback.isBlank()) {
            throw new IllegalArgumentException("gateway.models.fallback não pode ser vazio");
        }
        if (primary.equals(fallback)) {
            throw new IllegalArgumentException("gateway.models.primary e gateway.models.fallback devem ser diferentes");
        }
    }
}