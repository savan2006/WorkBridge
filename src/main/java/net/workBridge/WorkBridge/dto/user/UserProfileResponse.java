package net.workBridge.WorkBridge.dto.user;

import lombok.Data;

@Data
public class UserProfileResponse {

    private String userName;

    private String email;

    private String phoneNumber;

    private String gender;

    private boolean defaultAddress;

    private String houseNumber;

    private String street;

    private String areaName;

    private String city;

    private String state;

    private Integer pincode;

    private String country;

    private Double latitude;

    private Double longitude;

    private boolean active;

    private String createdAt;

    private String updatedAt;

    private String lastLoginAt;
}
