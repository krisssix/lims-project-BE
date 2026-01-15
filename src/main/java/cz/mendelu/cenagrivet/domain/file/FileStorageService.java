package cz.mendelu.cenagrivet.domain.file;

import cz.mendelu.cenagrivet.config.FileStorageProperties;
import cz.mendelu.cenagrivet.domain.measurement.Measurement;
import cz.mendelu.cenagrivet.domain.measurement.MeasurementRepository;
import cz.mendelu.cenagrivet.domain.project.Project;
import cz.mendelu.cenagrivet.domain.project.ProjectService;
import cz.mendelu.cenagrivet.utils.exceptions.NotFoundException;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

    /**
     * Allowed MIME types for file uploads.
     */
    private static final Set<String> ALLOWED_MIME_TYPES = Set.of(
            "application/pdf",
            "image/png",
            "image/jpeg",
            "image/jpg",
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // xlsx
            "application/vnd.ms-excel", // xls
            "text/csv",
            "text/plain");

    /**
     * Maximum file size in bytes (50 MB).
     */
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024;

    private final FileStorageProperties properties;
    private final FileObjectRepository fileObjectRepository;
    private final ProjectService projectService;
    private final MeasurementRepository measurementRepository;
    private Path uploadPath;

    public FileStorageService(
            FileStorageProperties properties,
            FileObjectRepository fileObjectRepository,
            ProjectService projectService,
            MeasurementRepository measurementRepository) {
        this.properties = properties;
        this.fileObjectRepository = fileObjectRepository;
        this.projectService = projectService;
        this.measurementRepository = measurementRepository;
    }

    @PostConstruct
    public void init() throws IOException {
        this.uploadPath = Paths.get(properties.getPath()).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadPath);
    }

    /**
     * Validates that the file's MIME type is in the whitelist.
     *
     * @param contentType the MIME type to validate
     * @throws IllegalArgumentException if MIME type is not allowed
     */
    public void validateMimeType(String contentType) {
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new IllegalArgumentException(
                    "File type not allowed. Permitted types: PDF, PNG, JPG, XLSX, CSV, TXT");
        }
    }

    /**
     * Validates that the file size is within limits.
     *
     * @param size file size in bytes
     * @throws IllegalArgumentException if file exceeds maximum size
     */
    public void validateFileSize(long size) {
        if (size > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size exceeds maximum allowed size of 50 MB");
        }
    }

    /**
     * Stores a file to disk and saves metadata to database (project-level).
     *
     * @param file      the uploaded file
     * @param projectId the project this file belongs to
     * @param username  the user who uploaded the file
     * @return the FileObject entity
     */
    @Transactional
    public FileObject store(MultipartFile file, Long projectId, String username) throws IOException {
        return storeInternal(file, projectId, null, username);
    }

    /**
     * Stores a file to disk linked to a specific measurement.
     *
     * @param file          the uploaded file
     * @param measurementId the measurement this file belongs to
     * @param username      the user who uploaded the file
     * @return the FileObject entity
     */
    @Transactional
    public FileObject storeForMeasurement(MultipartFile file, Long measurementId, String username) throws IOException {
        Measurement measurement = measurementRepository.findById(measurementId)
                .orElseThrow(() -> new NotFoundException("Measurement not found"));

        // Validate MIME type and size
        validateMimeType(file.getContentType());
        validateFileSize(file.getSize());

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String storageKey = UUID.randomUUID() + extension;
        Path targetPath = uploadPath.resolve(storageKey);

        // Copy file to disk
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        // Calculate SHA256
        String sha256 = calculateSha256(targetPath);

        // Create database record
        FileObject fo = new FileObject();
        fo.setStorageKey(storageKey);
        fo.setOriginalName(originalFilename);
        fo.setContentType(file.getContentType());
        fo.setSizeBytes(file.getSize());
        fo.setSha256(sha256);
        fo.setUploadedByUsername(username);
        fo.setMeasurement(measurement);
        fo.setProject(measurement.getProject()); // Also link to project for access control

        return fileObjectRepository.save(fo);
    }

    /**
     * Internal store method.
     */
    private FileObject storeInternal(MultipartFile file, Long projectId, Long measurementId, String username)
            throws IOException {
        Project project = projectService.getProjectById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

        // Validate MIME type and size
        validateMimeType(file.getContentType());
        validateFileSize(file.getSize());

        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }

        String storageKey = UUID.randomUUID() + extension;
        Path targetPath = uploadPath.resolve(storageKey);

        // Copy file to disk
        Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);

        // Calculate SHA256
        String sha256 = calculateSha256(targetPath);

        // Create database record
        FileObject fo = new FileObject();
        fo.setStorageKey(storageKey);
        fo.setOriginalName(originalFilename);
        fo.setContentType(file.getContentType());
        fo.setSizeBytes(file.getSize());
        fo.setSha256(sha256);
        fo.setUploadedByUsername(username);
        fo.setProject(project);

        return fileObjectRepository.save(fo);
    }

    /**
     * Calculate SHA256 hash of a file.
     */
    private String calculateSha256(Path filePath) {
        try {
            byte[] fileBytes = Files.readAllBytes(filePath);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(fileBytes);
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException | IOException e) {
            return null;
        }
    }

    /**
     * Gets a file by ID.
     */
    public Optional<FileObject> getById(Long id) {
        return fileObjectRepository.findById(id);
    }

    /**
     * Gets all files for a measurement.
     */
    public List<FileObject> getByMeasurementId(Long measurementId) {
        return fileObjectRepository.findByMeasurement_Id(measurementId);
    }

    /**
     * Loads file as a Resource for download.
     */
    public Resource loadAsResource(FileObject fileObject) throws MalformedURLException {
        Path filePath = uploadPath.resolve(fileObject.getStorageKey());
        Resource resource = new UrlResource(filePath.toUri());
        if (!resource.exists() || !resource.isReadable()) {
            throw new NotFoundException("File not found on disk: " + fileObject.getStorageKey());
        }
        return resource;
    }

    /**
     * Deletes a file from disk and database.
     */
    @Transactional
    public boolean delete(Long fileId) throws IOException {
        Optional<FileObject> optFile = fileObjectRepository.findById(fileId);
        if (optFile.isEmpty()) {
            return false;
        }
        FileObject fo = optFile.get();
        Path filePath = uploadPath.resolve(fo.getStorageKey());
        boolean diskDeleted = Files.deleteIfExists(filePath);
        fileObjectRepository.delete(fo);
        return diskDeleted;
    }

    /**
     * Deletes file by storage key.
     */
    @Transactional
    public boolean deleteByStorageKey(String storageKey) throws IOException {
        Optional<FileObject> optFile = fileObjectRepository.findByStorageKey(storageKey);
        if (optFile.isEmpty()) {
            return false;
        }
        FileObject fo = optFile.get();
        Path filePath = uploadPath.resolve(storageKey);
        boolean diskDeleted = Files.deleteIfExists(filePath);
        fileObjectRepository.delete(fo);
        return diskDeleted;
    }

    public Path getUploadPath() {
        return uploadPath;
    }

    /**
     * Returns the set of allowed MIME types.
     */
    public Set<String> getAllowedMimeTypes() {
        return ALLOWED_MIME_TYPES;
    }
}
