package com.fic.resource_management.common.client;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;

public final class HttpClientFactory {

    private HttpClientFactory() {
    }

    public static RestClient.Builder builder(String baseUrl) {
        return builder(baseUrl, Duration.ofSeconds(15));
    }

    public static RestClient.Builder builder(String baseUrl, Duration readTimeout) {
        URI uri = URI.create(baseUrl);

        if (uri.getHost() == null || !("http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme()))) {
            throw new IllegalArgumentException("Base URL must be an absolute HTTP(S) URL.");
        }

        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(readTimeout);
        return RestClient.builder().baseUrl(baseUrl).requestFactory(factory)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE);
    }
}
