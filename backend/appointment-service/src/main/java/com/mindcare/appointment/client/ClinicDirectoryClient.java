package com.mindcare.appointment.client;

import com.mindcare.appointment.dto.ClinicTimeSlotView;
import com.mindcare.appointment.dto.ConsultationFeeView;
import com.mindcare.appointment.dto.PsychiatristView;

import java.time.LocalDate;
import java.util.List;

public interface ClinicDirectoryClient {

    PsychiatristView getPsychiatrist(Long psychiatristId);

    List<ClinicTimeSlotView> listSlots(Long psychiatristId, LocalDate date);

    ConsultationFeeView getCurrentFee(Long psychiatristId);
}
