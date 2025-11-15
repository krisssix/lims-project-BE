package cz.mendelu.cenagrivet.domain.measurement.importing.ai;

import cz.mendelu.cenagrivet.domain.ai.EmbeddingGatewayClient;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplate;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateField;
import cz.mendelu.cenagrivet.domain.measurement.template.MeasurementTemplateRepository;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.apache.commons.text.similarity.JaroWinklerSimilarity;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AiImportService {
    private final MeasurementTemplateRepository templateRepo;
    private final EmbeddingGatewayClient gateway;
    private final String modelName;

    public AiImportService(MeasurementTemplateRepository templateRepo) {
        this.templateRepo = templateRepo;
        String base = Optional.ofNullable(System.getenv("AI_GATEWAY_BASE_URL")).orElse("http://localhost:8000");
        this.gateway = new EmbeddingGatewayClient(base);
        this.modelName = "all-MiniLM-L6-v2";
    }

    public SuggestMappingResponse suggest(SuggestMappingRequest req) {
        MeasurementTemplate t = templateRepo.findById(req.getTemplateId()).orElseThrow(NotFoundException::new);
        List<MeasurementTemplateField> fields = t.getFields();
        List<String> fieldNames = fields.stream().map(MeasurementTemplateField::getName).toList();
        List<String> headers = req.getHeaders() == null ? List.of() : req.getHeaders();

        double threshold = Optional.ofNullable(req.getThreshold()).orElse(0.52);

        // Normalize
        List<String> normFields = fieldNames.stream().map(AiImportService::norm).toList();
        List<String> normHeaders = headers.stream().map(AiImportService::norm).toList();

        Map<String, String> mapping = new LinkedHashMap<>();
        List<SuggestMappingResponse.Match> matches = new ArrayList<>();

        try {
            // Batch embed: fields + headers v jedné dávce kvůli výkonu
            List<String> all = new ArrayList<>(normFields);
            all.addAll(normHeaders);
            List<double[]> vecs = gateway.embedBatch(all);
            int fN = normFields.size();
            List<double[]> fVecs = vecs.subList(0, fN);
            List<double[]> hVecs = vecs.subList(fN, vecs.size());

            for (int i = 0; i < normHeaders.size(); i++) {
                double[] hv = hVecs.get(i);
                String originalHeader = headers.get(i);
                String bestField = null;
                double best = -1.0;
                for (int j = 0; j < normFields.size(); j++) {
                    double s = EmbeddingGatewayClient.cosine(hv, fVecs.get(j));
                    if (s > best) { best = s; bestField = fieldNames.get(j); }
                }
                if (bestField != null && best >= threshold) {
                    mapping.put(originalHeader, bestField);
                    matches.add(new SuggestMappingResponse.Match(originalHeader, bestField, best));
                }
            }
            return new SuggestMappingResponse(mapping, matches, modelName);
        } catch (RuntimeException gatewayDown) {
            // Fallback bez modelu (stále free)
            JaroWinklerSimilarity jw = new JaroWinklerSimilarity();
            for (int i = 0; i < normHeaders.size(); i++) {
                String nh = normHeaders.get(i);
                String original = headers.get(i);
                String bestField = null;
                double best = -1.0;
                for (int j = 0; j < normFields.size(); j++) {
                    double s = jw.apply(nh, normFields.get(j));
                    if (s > best) { best = s; bestField = fieldNames.get(j); }
                }
                if (bestField != null && best >= 0.90) {
                    mapping.put(original, bestField);
                    matches.add(new SuggestMappingResponse.Match(original, bestField, best));
                }
            }
            return new SuggestMappingResponse(mapping, matches, "fallback:jaro-winkler");
        }
    }

    private static String norm(String s) {
        String x = s == null ? "" : s;
        x = x.trim().toLowerCase(Locale.ROOT);
        x = x.replaceAll("[_\\-]+", " ");
        x = x.replaceAll("\\s+", " ");
        return x;
    }
}