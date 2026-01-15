package cz.mendelu.cenagrivet.domain.file;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FileObjectRepository extends JpaRepository<FileObject, Long> {

    Optional<FileObject> findByStorageKey(String storageKey);

    List<FileObject> findByProject_Id(Long projectId);

    List<FileObject> findByMeasurement_Id(Long measurementId);

    void deleteByStorageKey(String storageKey);
}
