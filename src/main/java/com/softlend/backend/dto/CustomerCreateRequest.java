package com.softlend.backend.dto;

import jakarta.validation.constraints.NotBlank;

public class CustomerCreateRequest {

    @NotBlank(message = "name is required")
    private String name;

    @NotBlank(message = "mobile is required")
    private String mobile;

    @NotBlank(message = "pan is required")
    private String pan;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getMobile() {
        return mobile;
    }

    public void setMobile(String mobile) {
        this.mobile = mobile;
    }

    public String getPan() {
        return pan;
    }

    public void setPan(String pan) {
        this.pan = pan;
    }
}
