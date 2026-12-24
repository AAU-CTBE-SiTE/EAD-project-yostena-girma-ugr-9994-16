package com.mindcare.clinic.repository;

import com.mindcare.clinic.domain.ConsultationFee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ConsultationFeeRepository extends JpaRepository<ConsultationFee, Long> {

    List<ConsultationFee> findByActiveTrueOrderByEffectiveFromDesc();

    Optional<ConsultationFee> findFirstByPsychiatristIsNullAndActiveTrueOrderByEffectiveFromDesc();

    Optional<ConsultationFee> findFirstByPsychiatristIdAndActiveTrueOrderByEffectiveFromDesc(Long psychiatristId);
}
