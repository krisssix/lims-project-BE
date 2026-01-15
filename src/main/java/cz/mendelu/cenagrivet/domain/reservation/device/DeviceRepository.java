package cz.mendelu.cenagrivet.domain.reservation.device;

import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface DeviceRepository extends CrudRepository<Device, Long> {

    Optional<Device> findByCode(String code);

    List<Device> findByActiveTrueOrderByNameAsc();

    List<Device> findAllByOrderByNameAsc();

    List<Device> findByProject_IdOrderByNameAsc(Long projectId);
}