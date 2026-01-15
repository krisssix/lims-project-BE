package cz.mendelu.cenagrivet.domain.measurement.template;

public class BulkStatusUpdateResponse {
    private int requested;
    private int updated;
    private int skipped;

    public BulkStatusUpdateResponse(int requested, int updated, int skipped) {
        this.requested = requested;
        this.updated = updated;
        this.skipped = skipped;
    }

    public int getRequested() {
        return requested;
    }

    public void setRequested(int requested) {
        this.requested = requested;
    }

    public int getUpdated() {
        return updated;
    }

    public void setUpdated(int updated) {
        this.updated = updated;
    }

    public int getSkipped() {
        return skipped;
    }

    public void setSkipped(int skipped) {
        this.skipped = skipped;
    }
}
