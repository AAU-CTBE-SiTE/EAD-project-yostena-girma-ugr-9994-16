package com.mindcare.clinic.config;

import com.mindcare.clinic.domain.ClinicInformation;
import com.mindcare.clinic.domain.ConsultationFee;
import com.mindcare.clinic.domain.Specialization;
import com.mindcare.clinic.repository.ClinicInformationRepository;
import com.mindcare.clinic.repository.ConsultationFeeRepository;
import com.mindcare.clinic.repository.SpecializationRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Component
public class DataSeeder implements ApplicationRunner {

    private final ClinicInformationRepository clinicInformationRepository;
    private final SpecializationRepository specializationRepository;
    private final ConsultationFeeRepository consultationFeeRepository;

    public DataSeeder(
            ClinicInformationRepository clinicInformationRepository,
            SpecializationRepository specializationRepository,
            ConsultationFeeRepository consultationFeeRepository
    ) {
        this.clinicInformationRepository = clinicInformationRepository;
        this.specializationRepository = specializationRepository;
        this.consultationFeeRepository = consultationFeeRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedClinic();
        seedSpecializations();
        seedDefaultFee();
    }

    private void seedClinic() {
        if (clinicInformationRepository.existsById(1L)) {
            return;
        }
        ClinicInformation clinic = new ClinicInformation();
        clinic.setId(1L);
        clinic.setName("MindCare Psychiatric Clinic");
        clinic.setDescription("MindCare provides psychiatric consultations, follow-up care, and appointment scheduling for patients.");
        clinic.setAddress("Bole Road");
        clinic.setCity("Addis Ababa");
        clinic.setPhoneNumber("+251111000000");
        clinic.setEmail("clinic@mindcare.local");
        clinic.setOpeningHours("Monday to Friday, 08:00-17:00");
        clinicInformationRepository.save(clinic);
    }

    private void seedSpecializations() {
        List<String[]> defaults = List.of(
                new String[]{"Adult Psychiatry", "Assessment and treatment for adult patients"},
                new String[]{"Child and Adolescent Psychiatry", "Assessment and treatment for children and adolescents"},
                new String[]{"Addiction Psychiatry", "Care related to substance use and addictive disorders"}
        );
        for (String[] item : defaults) {
            if (!specializationRepository.existsByNameIgnoreCase(item[0])) {
                Specialization specialization = new Specialization();
                specialization.setName(item[0]);
                specialization.setDescription(item[1]);
                specializationRepository.save(specialization);
            }
        }
    }

    private void seedDefaultFee() {
        if (consultationFeeRepository.findFirstByPsychiatristIsNullAndActiveTrueOrderByEffectiveFromDesc().isPresent()) {
            return;
        }
        ConsultationFee fee = new ConsultationFee();
        fee.setAmount(new BigDecimal("1500.00"));
        fee.setCurrency("ETB");
        fee.setDurationMinutes(60);
        fee.setActive(true);
        fee.setEffectiveFrom(LocalDate.now());
        consultationFeeRepository.save(fee);
    }
}
