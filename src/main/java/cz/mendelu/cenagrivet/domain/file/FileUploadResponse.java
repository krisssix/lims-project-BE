package cz.mendelu.cenagrivet.domain.file;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class FileUploadResponse {
    private Long id;
    private String storageKey;
    private String originalName;
    private String contentType;
    private Long sizeBytes;
    private Long createdAt;
    private String downloadUrl;
    private Long measurementId;
    private String uploadedByUsername;

    public FileUploadResponse(FileObject fo) {
        this.id = fo.getId();
        this.storageKey = fo.getStorageKey();
        this.originalName = fo.getOriginalName();
        this.contentType = fo.getContentType();
        this.sizeBytes = fo.getSizeBytes();
        this.createdAt = fo.getCreatedAt();
        this.downloadUrl = "files/" + fo.getId() + "/download";
        this.measurementId = fo.getMeasurement() != null ? fo.getMeasurement().getId() : null;
        this.uploadedByUsername = fo.getUploadedByUsername();
    }
}
