package cz.mendelu.cenagrivet.domain.measurement.template;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;
import java.util.stream.Collectors;

@Data
@AllArgsConstructor
public class TemplateBlockResponse {

    private Long id;
    private Integer blockIndex;
    private String title;
    private List<TemplateFieldResponse> fields;

    public TemplateBlockResponse(MeasurementTemplateBlock block) {
        this.id = block.getId();
        this.blockIndex = block.getBlockIndex();
        this.title = block.getTitle();
        this.fields = block.getFields().stream()
                .map(TemplateFieldResponse::new)
                .collect(Collectors.toList());
    }
}