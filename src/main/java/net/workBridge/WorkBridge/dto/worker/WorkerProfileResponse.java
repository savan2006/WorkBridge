package net.workBridge.WorkBridge.dto.worker;

import lombok.Data;

@Data
public class WorkerProfileResponse {

    private String userName;

    private String email;

    private String phoneNumber;

    private String gender;

    private String profession;

    private Integer experience;

    private String description;

    private String houseNumber;

    private String street;

    private String areaName;

    private String city;

    private String state;

    private Integer pincode;

    private String country;

    private Double latitude;

    private Double longitude;

    private Double averageRating;

    private Integer totalReviews;

    private Integer completedJobs;

    private boolean available;

    private boolean verified;

    private String createdAt;

    private String updatedAt;
}
