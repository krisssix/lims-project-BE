package cz.mendelu.cenagrivet.domain.measurement.importing;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service for managing import profiles (device recognition, typical headers).
 * Provides "memory" for similar imports.
 */
@Service
public class ImportProfileService {
    
    private final ObjectMapper mapper = new ObjectMapper();
    
    // In-memory cache of profiles per project
    // In production, this could be stored in DB
    private final Map<Long, List<ImportProfile>> profileCache = new ConcurrentHashMap<>();
    
    public record ImportProfile(
        String deviceCode,
        List<String> typicalHeaders,
        Map<String, String> typicalTypes,
        long lastUsed
    ) {}
    
    public void saveProfile(Long projectId, ImportProfile profile) {
        profileCache.compute(projectId, (k, existing) -> {
            List<ImportProfile> profiles = existing != null ?  new ArrayList<>(existing) : new ArrayList<>();
            
            // Update or add profile
            boolean found = false;
            for (int i = 0; i < profiles.size(); i++) {
                if (profiles.get(i).deviceCode().equals(profile.deviceCode())) {
                    profiles.set(i, profile);
                    found = true;
                    break;
                }
            }
            if (!found) {
                profiles.add(profile);
            }
            
            // Keep only last 20 profiles per project
            profiles.sort((a, b) -> Long.compare(b.lastUsed(), a.lastUsed()));
            if (profiles.size() > 20) {
                profiles = profiles.subList(0, 20);
            }
            
            return profiles;
        });
    }
    
    public Optional<ImportProfile> findMatchingProfile(Long projectId, List<String> headers) {
        List<ImportProfile> profiles = profileCache.get(projectId);
        if (profiles == null || profiles.isEmpty() || headers == null || headers.isEmpty()) {
            return Optional.empty();
        }
        
        Set<String> normalizedHeaders = new HashSet<>();
        for (String h : headers) {
            normalizedHeaders.add(normalize(h));
        }
        
        ImportProfile bestMatch = null;
        double bestScore = 0;
        
        for (ImportProfile profile : profiles) {
            Set<String> profileHeaders = new HashSet<>();
            for (String h : profile.typicalHeaders()) {
                profileHeaders.add(normalize(h));
            }
            
            int matches = 0;
            for (String h : normalizedHeaders) {
                if (profileHeaders.contains(h)) matches++;
            }
            
            double score = (double) matches / Math.max(normalizedHeaders.size(), profileHeaders.size());
            
            if (score > bestScore && score >= 0.5) {
                bestScore = score;
                bestMatch = profile;
            }
        }
        
        return Optional.ofNullable(bestMatch);
    }
    
    private String normalize(String h) {
        if (h == null) return "";
        return h.trim().toLowerCase(Locale.ROOT)
            .replaceAll("\\s+", "_")
            .replaceAll("[^a-z0-9_]", "_")
            .replaceAll("_+", "_");
    }
}