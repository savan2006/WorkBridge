package net.workBridge.WorkBridge.dto.admin;

    import lombok.Data;

    @Data
    public class AdminWorkerResponse {

        private String id;

        private String userName;

        private String email;

        private String phoneNumber;

        private String profession;

        private String gender;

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

        private Boolean active;

        private Boolean verified;

        private Boolean available;

        private Long totalCompletedJobs;

        private Double averageRating;

        private Integer totalReviews;
    }
