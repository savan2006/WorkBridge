package net.workBridge.WorkBridge.dto.admin;

import lombok.Data;

@Data
public class AdminUserResponse {

    private String id;

    private String userName;

    private String email;

    private String phoneNumber;

    private String gender;

    private String houseNumber;

    private String street;

    private String areaName;

    private String city;

    private String state;

    private Integer pincode;

    private String country;

    private Double latitude;

    private Double longitude;

    private Boolean active;

    private String createdAt;

    private String updatedAt;

    private String lastLoginAt;
}
