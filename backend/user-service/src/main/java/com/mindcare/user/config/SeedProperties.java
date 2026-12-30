package com.mindcare.user.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "mindcare.seed")
public class SeedProperties {

    private String adminEmail;
    private String adminPassword;
    private String adminFirstName;
    private String adminLastName;
    private String patientEmail;
    private String patientPassword;
    private String patientFirstName;
    private String patientLastName;
    private String receptionistEmail;
    private String receptionistPassword;
    private String receptionistFirstName;
    private String receptionistLastName;
    private String psychiatristEmail;
    private String psychiatristPassword;
    private String psychiatristFirstName;
    private String psychiatristLastName;

    public String getAdminEmail() {
        return adminEmail;
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail;
    }

    public String getAdminPassword() {
        return adminPassword;
    }

    public void setAdminPassword(String adminPassword) {
        this.adminPassword = adminPassword;
    }

    public String getAdminFirstName() {
        return adminFirstName;
    }

    public void setAdminFirstName(String adminFirstName) {
        this.adminFirstName = adminFirstName;
    }

    public String getAdminLastName() {
        return adminLastName;
    }

    public void setAdminLastName(String adminLastName) {
        this.adminLastName = adminLastName;
    }

    public String getPatientEmail() {
        return patientEmail;
    }

    public void setPatientEmail(String patientEmail) {
        this.patientEmail = patientEmail;
    }

    public String getPatientPassword() {
        return patientPassword;
    }

    public void setPatientPassword(String patientPassword) {
        this.patientPassword = patientPassword;
    }

    public String getPatientFirstName() {
        return patientFirstName;
    }

    public void setPatientFirstName(String patientFirstName) {
        this.patientFirstName = patientFirstName;
    }

    public String getPatientLastName() {
        return patientLastName;
    }

    public void setPatientLastName(String patientLastName) {
        this.patientLastName = patientLastName;
    }

    public String getReceptionistEmail() {
        return receptionistEmail;
    }

    public void setReceptionistEmail(String receptionistEmail) {
        this.receptionistEmail = receptionistEmail;
    }

    public String getReceptionistPassword() {
        return receptionistPassword;
    }

    public void setReceptionistPassword(String receptionistPassword) {
        this.receptionistPassword = receptionistPassword;
    }

    public String getReceptionistFirstName() {
        return receptionistFirstName;
    }

    public void setReceptionistFirstName(String receptionistFirstName) {
        this.receptionistFirstName = receptionistFirstName;
    }

    public String getReceptionistLastName() {
        return receptionistLastName;
    }

    public void setReceptionistLastName(String receptionistLastName) {
        this.receptionistLastName = receptionistLastName;
    }

    public String getPsychiatristEmail() {
        return psychiatristEmail;
    }

    public void setPsychiatristEmail(String psychiatristEmail) {
        this.psychiatristEmail = psychiatristEmail;
    }

    public String getPsychiatristPassword() {
        return psychiatristPassword;
    }

    public void setPsychiatristPassword(String psychiatristPassword) {
        this.psychiatristPassword = psychiatristPassword;
    }

    public String getPsychiatristFirstName() {
        return psychiatristFirstName;
    }

    public void setPsychiatristFirstName(String psychiatristFirstName) {
        this.psychiatristFirstName = psychiatristFirstName;
    }

    public String getPsychiatristLastName() {
        return psychiatristLastName;
    }

    public void setPsychiatristLastName(String psychiatristLastName) {
        this.psychiatristLastName = psychiatristLastName;
    }
}
