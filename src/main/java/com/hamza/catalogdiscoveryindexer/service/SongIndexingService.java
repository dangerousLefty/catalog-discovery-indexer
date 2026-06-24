package com.hamza.catalogdiscoveryindexer.service;

import com.hamza.catalogdiscoveryindexer.model.Song;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
public class SongIndexingService {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final String endpoint;
    private final String username;
    private final String password;
    private final String indexName;

    public SongIndexingService(
            ObjectMapper objectMapper,
            @Value("${opensearch.endpoint}") String endpoint,
            @Value("${opensearch.username}") String username,
            @Value("${opensearch.password}") String password,
            @Value("${opensearch.index-name}") String indexName
    ) {
        this.httpClient = HttpClient.newHttpClient();
        this.objectMapper = objectMapper;
        this.endpoint = endpoint;
        this.username = username;
        this.password = password;
        this.indexName = indexName;
    }

    public void indexSong(Song song) {
        try {
            Map<String, Object> document = new HashMap<>();
            document.put("songId", song.getSongId());
            document.put("authorId", song.getAuthorId());
            document.put(
                    "releaseDate",
                    song.getReleaseDate() == null ? null : song.getReleaseDate().toInstant().toString()
            );
            document.put("durationInSeconds", song.getDurationInSeconds());
            document.put("artifactUri", song.getArtifactUri());

            String jsonBody = objectMapper.writeValueAsString(document);

            String auth = username + ":" + password;
            String encodedAuth = Base64.getEncoder()
                    .encodeToString(auth.getBytes(StandardCharsets.UTF_8));

            String url = "https://" + endpoint + "/" + indexName + "/_doc/" + song.getSongId();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Basic " + encodedAuth)
                    .header("Content-Type", "application/json")
                    .PUT(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new RuntimeException(
                        "Failed to index song. Status: " + response.statusCode()
                                + ", Body: " + response.body()
                );
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed to index song in OpenSearch", e);
        }
    }
}