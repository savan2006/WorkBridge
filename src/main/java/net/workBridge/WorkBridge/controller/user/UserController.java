package net.workBridge.WorkBridge.controller.user;

import net.workBridge.WorkBridge.dto.request.ServiceRequestResponse;
import net.workBridge.WorkBridge.dto.user.UserProfileResponse;
import net.workBridge.WorkBridge.service.user.UserDashboardService;
import net.workBridge.WorkBridge.service.user.UserService;
import net.workBridge.WorkBridge.entity.user.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/user")
@Slf4j
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private UserDashboardService userDashboardService;


    // ====================================================
    // GET LOGGED-IN USER
    // ====================================================

    @GetMapping
    public ResponseEntity<UserProfileResponse> getUser() {

        String userName = getAuthenticatedUserName();

        User user = userService.findByUsername(userName);

        if (user == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(convertToProfileResponse(user));
    }


    // ====================================================
    // DEACTIVATE LOGGED-IN USER
    // ====================================================

    @DeleteMapping
    public ResponseEntity<String> deleteUser() {

        String userName = getAuthenticatedUserName();

        User user = userService.deleteUserByUsername(userName);

        if (user == null) {

            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body("User not found.");
        }

        SecurityContextHolder.clearContext();

        log.info("User account deactivated: userName={}", userName);

        return ResponseEntity.ok("User account deactivated successfully.");
    }


    // ====================================================
    // CURRENT JOBS
    // ====================================================

    @GetMapping("/jobs/current")
    public ResponseEntity<List<ServiceRequestResponse>> currentJobs() {

        return ResponseEntity.ok(
                userDashboardService.currentJobs(getAuthenticatedUserName())
        );
    }


    // ====================================================
    // JOB HISTORY
    // ====================================================

    @GetMapping("/jobs/history")
    public ResponseEntity<List<ServiceRequestResponse>> history() {

        return ResponseEntity.ok(
                userDashboardService.history(getAuthenticatedUserName())
        );
    }


    // ====================================================
    // USERNAME
    // ====================================================

    private String getAuthenticatedUserName() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new SecurityException("Authentication is required");
        }

        return authentication.getName();
    }


    // ====================================================
    // USER → PROFILE DTO
    // ====================================================

    private UserProfileResponse convertToProfileResponse(User user) {

        UserProfileResponse response = new UserProfileResponse();

        response.setUserName(user.getUserName());
        response.setEmail(user.getEmail());
        response.setPhoneNumber(user.getPhoneNumber());
        response.setGender(user.getGender());
        response.setDefaultAddress(user.isDefaultAddress());
        response.setHouseNumber(user.getHouseNumber());
        response.setStreet(user.getStreet());
        response.setAreaName(user.getAreaName());
        response.setCity(user.getCity());
        response.setState(user.getState());
        response.setPincode(user.getPincode());
        response.setCountry(user.getCountry());
        response.setLatitude(user.getLatitude());
        response.setLongitude(user.getLongitude());
        response.setActive(user.isActive());

        if (user.getCreatedAt() != null) {
            response.setCreatedAt(user.getCreatedAt().toString());
        }

        if (user.getUpdatedAt() != null) {
            response.setUpdatedAt(user.getUpdatedAt().toString());
        }

        if (user.getLastLoginAt() != null) {
            response.setLastLoginAt(user.getLastLoginAt().toString());
        }

        return response;
    }
}
