package cz.mendelu.cenagrivet.domain.file;

import cz.mendelu.cenagrivet.config.FileStorageProperties;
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
import java.util.Optional;
import java.util.UUID;

@Service
public class FileStorageService {

    private final FileStorageProperties properties;
    private final FileObjectRepository fileObjectRepository;
    private final ProjectService projectService;
    private Path uploadPath;

    public FileStorageService(
            FileStorageProperties properties,
            FileObjectRepository fileObjectRepository,
            ProjectService projectService) {
        this.properties = properties;
        this.fileObjectRepository = fileObjectRepository;
        this.projectService = projectService;
    }

    @PostConstruct
    public void init() throws IOException {
        this.uploadPath = Paths.get(properties.getPath()).toAbsolutePath().normalize();
        Files.createDirectories(this.uploadPath);
    }

    /**
     * Stores a file to disk and saves metadata to database.
     *
     * @param file      the uploaded file
     * @param projectId the project this file belongs to
     * @param username  the user who uploaded the file
     * @return the FileObject entity
     */
    @Transactional
    public FileObject store(MultipartFile file, Long projectId, String username) throws IOException {
        Project project = projectService.getProjectById(projectId)
                .orElseThrow(() -> new NotFoundException("Project not found"));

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
        String sha256 = null;
        try {
            byte[] fileBytes = Files.readAllBytes(targetPath);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(fileBytes);
            sha256 = HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            // Ignore - sha256 will be null
        }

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
     * Gets a file by ID.
     */
    public Optional<FileObject> getById(Long id) {
        return fileObjectRepository.findById(id);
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
}
