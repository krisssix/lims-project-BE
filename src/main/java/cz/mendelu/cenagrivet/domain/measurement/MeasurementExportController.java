package cz.mendelu.cenagrivet.domain.measurement;

import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.bind.annotation.*;

import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/measurements-export")
@CrossOrigin(origins = "http://localhost:3000")
public class MeasurementExportController {

    private final MeasurementService service;

    public MeasurementExportController(MeasurementService service) {
        this.service = service;
    }

    @GetMapping("/project/{projectId}/csv")
    public void exportCsv(@PathVariable Long projectId, HttpServletResponse resp) throws Exception {
        List<Measurement> list = service.listAll(projectId);
        String file = URLEncoder.encode("measurements_" + projectId + ".csv", StandardCharsets.UTF_8);

        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename*=UTF-8''" + file);

        try (PrintWriter w = resp.getWriter()) {
            w.println("id;timestamp;type;unit;value;template;groupId;values");
            for (Measurement m : list) {
                String values = (m.getValues() == null ? "" : m.getValues().stream()
                        .map(v -> v.getName() + ":" + (v.getNumberValue()!=null ? v.getNumberValue()
                                : v.getTextValue()!=null ? v.getTextValue()
                                : v.getBoolValue()!=null ? v.getBoolValue()
                                : v.getDateValue()!=null ? v.getDateValue()
                                : v.getFileUrl()!=null ? v.getFileUrl()
                                : ""))
                        .reduce((a,b) -> a + "|" + b).orElse(""));
                w.printf("%d;%d;%s;%s;%s;%s;%s;%s%n",
                        m.getId(),
                        m.getTimestamp().toEpochMilli(),
                        nullToEmpty(m.getType()),
                        nullToEmpty(m.getUnit()),
                        m.getValue() != null ? m.getValue() : "",
                        m.getTemplate()!=null ? m.getTemplate().getName() : "",
                        nullToEmpty(m.getGroupId()),
                        values.replaceAll("[\\r\\n;]", " ")
                );
            }
        }
    }

    private String nullToEmpty(Object o) { return o == null ? "" : String.valueOf(o); }
}