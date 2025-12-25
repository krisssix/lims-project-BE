package cz.mendelu.cenagrivet.domain.measurement.value;

import cz.mendelu.cenagrivet.domain.file.FileObject;
import lombok.Data;

@Data
public class MeasuredValueResponse {
    private Long id;
    private Integer orderIndex;
    private Integer recordIndex;
    private Integer blockIndex;
    private String name;
    private String type;

    private Double numberValue;
    private String textValue;
    private Boolean boolValue;
    private Long dateValue;

    @Deprecated
    private String fileUrl; // Deprecated

    private FileInfo file; // New file info

    public MeasuredValueResponse(MeasurementValue mv) {
        this.id = mv.getId();
        this.orderIndex = mv.getOrderIndex();
        this.recordIndex = mv.getRecordIndex();
        this.blockIndex = mv.getBlockIndex();
        this.name = mv.getName();
        this.type = mv.getType();
        this.numberValue = mv.getNumberValue();
        this.textValue = mv.getTextValue();
        this.boolValue = mv.getBoolValue();
        this.dateValue = mv.getDateValue();
        this.fileUrl = mv.getFileUrl();

        if (mv.getFile() != null) {
            this.file = new FileInfo(mv.getFile());
        }
    }

    @Data
    public static class FileInfo {
        private Long id;
        private String originalName;
        private String contentType;
        private Long sizeBytes;
        private String downloadUrl;

        public FileInfo(FileObject fo) {
            this.id = fo.getId();
            this.originalName = fo.getOriginalName();
            this.contentType = fo.getContentType();
            this.sizeBytes = fo.getSizeBytes();
            this.downloadUrl = "/files/" + fo.getId() + "/download";
        }
    }
}