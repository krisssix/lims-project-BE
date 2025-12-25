package cz.mendelu.cenagrivet.domain.file;

import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import cz.mendelu.cenagrivet.utils.response.ObjectResponse;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/files")
@CrossOrigin(origins = "http://localhost:3000")
public class FileController {

    private final FileStorageService storageService;

    public FileController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    /**
     * Upload a file to a project.
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ObjectResponse<FileUploadResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam("projectId") Long projectId,
            @AuthenticationPrincipal Jwt jwt) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("File cannot be empty");
        }

        String username = null;
        if (jwt != null) {
            username = jwt.getClaim("preferred_username");
        }

        try {
            FileObject saved = storageService.store(file, projectId, username);
            FileUploadResponse response = new FileUploadResponse(saved);
            return ObjectResponse.of(response, r -> r);
        } catch (Exception e) {
            throw new RuntimeException("Failed to upload file: " + e.getMessage(), e);
        }
    }

    /**
     * Get file info by ID.
     */
    @GetMapping("/{id}")
    @ResponseStatus(HttpStatus.OK)
    public ObjectResponse<FileUploadResponse> getFile(@PathVariable Long id) {
        FileObject fo = storageService.getById(id)
                .orElseThrow(() -> new NotFoundException("File not found"));
        FileUploadResponse response = new FileUploadResponse(fo);
        return ObjectResponse.of(response, r -> r);
    }

    /**
     * Download a file by ID.
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@PathVariable Long id) {
        FileObject fo = storageService.getById(id)
                .orElseThrow(() -> new NotFoundException("File not found"));

        try {
            Resource resource = storageService.loadAsResource(fo);

            String contentType = fo.getContentType();
            if (contentType == null) {
                contentType = "application/octet-stream";
            }

            String filename = fo.getOriginalName() != null ? fo.getOriginalName() : fo.getStorageKey();

            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                    .body(resource);
        } catch (Exception e) {
            throw new RuntimeException("Failed to download file: " + e.getMessage(), e);
        }
    }

    /**
     * Delete a file by ID.
     */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        try {
            storageService.delete(id);
        } catch (Exception e) {
            throw new RuntimeException("Failed to delete file: " + e.getMessage(), e);
        }
    }
}
