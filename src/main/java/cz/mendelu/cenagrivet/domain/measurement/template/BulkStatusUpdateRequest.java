package cz.mendelu.cenagrivet.domain.measurement.template;

import java.util.List;

public class BulkStatusUpdateRequest {
    private List<Long> templateIds;
    private TemplateStatus targetStatus;

    public List<Long> getTemplateIds() {
        return templateIds;
    }

    public void setTemplateIds(List<Long> templateIds) {
        this.templateIds = templateIds;
    }

    public TemplateStatus getTargetStatus() {
        return targetStatus;
    }

    public void setTargetStatus(TemplateStatus targetStatus) {
        this.targetStatus = targetStatus;
    }
}
