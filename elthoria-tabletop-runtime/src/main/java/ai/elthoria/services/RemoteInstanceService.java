package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.BuffDTO;
import ai.elthoria.models.dto.ClassFeatureDTO;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.models.dto.RaceDTO;
import ai.elthoria.repositories.RemoteInstanceRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.Item;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Service for managing remote Campaign Builder instances and fetching data from them.
 */
@Slf4j
@Service
public class RemoteInstanceService {

    @Autowired
    private RemoteInstanceRepository remoteInstanceRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private HttpClient createHttpClient(RemoteInstance instance) {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(instance.getConnectionTimeoutMs()))
                .build();
    }

    /**
     * Test connection to a remote instance.
     */
    public boolean testConnection(RemoteInstance instance) {
        try {
            HttpClient client = createHttpClient(instance);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(instance.getFullUrl("/api/feats")))
                    .timeout(Duration.ofMillis(instance.getReadTimeoutMs()))
                    .GET()
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            boolean success = response.statusCode() == 200;
            updateConnectionStatus(instance, success ? "SUCCESS" : "FAILED");

            return success;
        } catch (Exception e) {
            log.error("Failed to connect to remote instance: " + instance.getBaseUrl(), e);
            updateConnectionStatus(instance, "FAILED: " + e.getMessage());
            return false;
        }
    }

    @Transactional
    protected void updateConnectionStatus(RemoteInstance instance, String status) {
        instance.setLastConnectedAt(LocalDateTime.now());
        instance.setLastConnectionStatus(status);
        remoteInstanceRepository.save(instance);
    }

    /**
     * Fetch all feats from remote instance.
     */
    public List<Feat> fetchRemoteFeats(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/feats");
        String json = fetchData(instance, url);
        return objectMapper.readValue(json, new TypeReference<List<Feat>>() {});
    }

    /**
     * Fetch all spells from remote instance.
     */
    public List<Spell> fetchRemoteSpells(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/spells");
        String json = fetchData(instance, url);
        return objectMapper.readValue(json, new TypeReference<List<Spell>>() {});
    }

    /**
     * Fetch all classes from remote instance.
     */
    public List<RPGClass> fetchRemoteClasses(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/classes");
        String json = fetchData(instance, url);
        return objectMapper.readValue(json, new TypeReference<List<RPGClass>>() {});
    }

    /**
     * Fetch all races from remote instance.
     */
    public List<Race> fetchRemoteRaces(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/races");
        String json = fetchData(instance, url);
        try {
            List<RaceDTO> dtos = objectMapper.readValue(json, new TypeReference<List<RaceDTO>>() {});
            log.info("Successfully deserialized {} race DTOs from remote", dtos.size());
            return dtos.stream()
                    .map(dto -> {
                        try {
                            return dto.mapToEntity(true);
                        } catch (Exception e) {
                            log.error("Failed to convert race DTO: {}", dto.getName(), e);
                            return null;
                        }
                    })
                    .filter(r -> r != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to fetch/convert remote races", e);
            return new ArrayList<>();
        }
    }

    /**
     * Fetch all items from remote instance.
     */
    public List<Item> fetchRemoteItems(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/items");
        String json = fetchData(instance, url);
        return objectMapper.readValue(json, new TypeReference<List<Item>>() {});
    }

    /**
     * Fetch all characters from remote instance.
     */
    public List<RPGCharacter> fetchRemoteCharacters(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/characters");
        String json = fetchData(instance, url);
        try {
            List<RPGCharacterDTO> dtos = objectMapper.readValue(json, new TypeReference<List<RPGCharacterDTO>>() {});
            log.info("Successfully deserialized {} character DTOs from remote", dtos.size());

            List<RPGCharacter> characters = new ArrayList<>();
            for (int i = 0; i < dtos.size(); i++) {
                try {
                    RPGCharacterDTO dto = dtos.get(i);
                    log.info("Converting character DTO {} of {}: {}", i + 1, dtos.size(), dto.getName());
                    RPGCharacter character = dto.mapToEntity(true);
                    characters.add(character);
                    log.info("Successfully converted character: {}", dto.getName());
                } catch (Exception e) {
                    log.error("Failed to convert character DTO to entity at index {}: {}", i, e.getMessage(), e);
                    // Continue with other characters instead of failing completely
                }
            }
            log.info("Successfully converted {} out of {} characters", characters.size(), dtos.size());
            return characters;
        } catch (Exception e) {
            log.error("Failed to fetch/convert remote characters", e);
            // Return empty list instead of throwing - allows other entity types to still work
            return new ArrayList<>();
        }
    }

    public List<ClassFeature> fetchRemoteClassFeatures(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/class-features");
        String json = fetchData(instance, url);
        try {
            List<ClassFeatureDTO> dtos = objectMapper.readValue(json, new TypeReference<List<ClassFeatureDTO>>() {});
            log.info("Successfully deserialized {} classFeature DTOs from remote", dtos.size());
            return dtos.stream()
                    .map(dto -> {
                        try {
                            return dto.mapToEntity(true);
                        } catch (Exception e) {
                            log.error("Failed to convert classFeature DTO: {}", dto.getName(), e);
                            return null;
                        }
                    })
                    .filter(c -> c != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to fetch/convert remote classFeatures", e);
            return new ArrayList<>();
        }
    }

    public List<Buff> fetchRemoteBuffs(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/buffs");
        String json = fetchData(instance, url);
        try {
            List<BuffDTO> dtos = objectMapper.readValue(json, new TypeReference<List<BuffDTO>>() {});
            log.info("Successfully deserialized {} buff DTOs from remote", dtos.size());
            return dtos.stream()
                    .map(dto -> {
                        try {
                            return dto.mapToEntity(true);
                        } catch (Exception e) {
                            log.error("Failed to convert buff DTO: {}", dto.getName(), e);
                            return null;
                        }
                    })
                    .filter(b -> b != null)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Failed to fetch/convert remote buffs", e);
            return new ArrayList<>();
        }
    }

    public List<ResourcePool> fetchRemoteResourcePools(RemoteInstance instance) throws IOException, InterruptedException {
        String url = instance.getFullUrl("/api/resource-pools");
        String json = fetchData(instance, url);
        return objectMapper.readValue(json, new TypeReference<List<ResourcePool>>() {});
    }

    /**
     * Generic method to fetch data from remote instance.
     */
    private String fetchData(RemoteInstance instance, String url) throws IOException, InterruptedException {
        HttpClient client = createHttpClient(instance);

        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMillis(instance.getReadTimeoutMs()))
                .GET();

        // Add authentication if configured
        if (instance.getApiKey() != null && !instance.getApiKey().isEmpty()) {
            requestBuilder.header("X-API-Key", instance.getApiKey());
        } else if (instance.getUsername() != null && !instance.getUsername().isEmpty()) {
            String auth = instance.getUsername() + ":" +
                         (instance.getPassword() != null ? instance.getPassword() : "");
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            requestBuilder.header("Authorization", "Basic " + encodedAuth);
        }

        HttpRequest request = requestBuilder.build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IOException("Failed to fetch data from " + url + ". Status: " + response.statusCode());
        }

        updateConnectionStatus(instance, "SUCCESS");
        return response.body();
    }

    // CRUD operations for RemoteInstance

    @Transactional
    public RemoteInstance createRemoteInstance(RemoteInstance instance) {
        instance.setCreatedAt(LocalDateTime.now());
        return remoteInstanceRepository.save(instance);
    }

    @Transactional
    public RemoteInstance updateRemoteInstance(RemoteInstance instance) {
        return remoteInstanceRepository.save(instance);
    }

    @Transactional
    public void deleteRemoteInstance(Long id) {
        remoteInstanceRepository.deleteById(id);
    }

    public RemoteInstance getRemoteInstance(Long id) {
        return remoteInstanceRepository.findById(id).orElse(null);
    }

    public List<RemoteInstance> getAllRemoteInstances() {
        return remoteInstanceRepository.findAll();
    }

    public List<RemoteInstance> getActiveRemoteInstances() {
        return remoteInstanceRepository.findByActiveTrue();
    }
}
