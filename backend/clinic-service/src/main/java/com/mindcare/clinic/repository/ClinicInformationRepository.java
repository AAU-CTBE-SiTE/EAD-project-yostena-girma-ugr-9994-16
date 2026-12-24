package com.mindcare.clinic.repository;

import com.mindcare.clinic.domain.ClinicInformation;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClinicInformationRepository extends JpaRepository<ClinicInformation, Long> {
}
