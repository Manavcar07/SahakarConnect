
package com.sahakarconnect.dto;

public class WorkerRegistrationRequest {

    private String fullName;
    private String email;
    private String mobileNumber;
    private String address;
    private String skillCategory;
    private String additionalSkills;
    private Integer experienceYears;
    private String certificationDetails;
    private Long societyId;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getMobileNumber() { return mobileNumber; }
    public void setMobileNumber(String mobileNumber) { this.mobileNumber = mobileNumber; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getSkillCategory() { return skillCategory; }
    public void setSkillCategory(String skillCategory) { this.skillCategory = skillCategory; }

    public String getAdditionalSkills() { return additionalSkills; }
    public void setAdditionalSkills(String additionalSkills) { this.additionalSkills = additionalSkills; }

    public Integer getExperienceYears() { return experienceYears; }
    public void setExperienceYears(Integer experienceYears) { this.experienceYears = experienceYears; }

    public String getCertificationDetails() { return certificationDetails; }
    public void setCertificationDetails(String certificationDetails) {
        this.certificationDetails = certificationDetails;
    }

    public Long getSocietyId() { return societyId; }
    public void setSocietyId(Long societyId) { this.societyId = societyId; }
}
