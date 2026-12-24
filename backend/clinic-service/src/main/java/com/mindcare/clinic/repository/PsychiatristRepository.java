package com.mindcare.clinic.repository;

import com.mindcare.clinic.domain.Psychiatrist;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface PsychiatristRepository extends JpaRepository<Psychiatrist, Long>, JpaSpecificationExecutor<Psychiatrist> {

    Optional<Psychiatrist> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    boolean existsByLicenseNumberIgnoreCase(String licenseNumber);

    java.util.Optional<Psychiatrist> findByLicenseNumberIgnoreCase(String licenseNumber);
}
