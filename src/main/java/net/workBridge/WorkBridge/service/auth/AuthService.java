package net.workBridge.WorkBridge.service.auth;

import net.workBridge.WorkBridge.dto.auth.AdminSignupRequest;
import net.workBridge.WorkBridge.dto.auth.UserSignupRequest;
import net.workBridge.WorkBridge.dto.auth.WorkerSignupRequest;
import net.workBridge.WorkBridge.entity.admin.Admin;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.auth.UsernameRegistry;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.exception.common.DuplicateUsernameException;
import net.workBridge.WorkBridge.service.location.GeoCordingService;
import net.workBridge.WorkBridge.repository.auth.UsernameRegistryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Locale;
import net.workBridge.WorkBridge.service.admin.AdminService;
import net.workBridge.WorkBridge.service.user.UserService;
import net.workBridge.WorkBridge.service.worker.WorkerService;

@Service
public class AuthService {

    @Autowired
    private UserService userService;

    @Autowired
    private WorkerService workerService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private GeoCordingService geoCordingService;

    @Autowired
    private UsernameRegistryRepository usernameRegistryRepository;


    // ====================================================
    // CLEAN USERNAME
    // ====================================================

    private String cleanUsername(String userName) {

        if (userName == null || userName.isBlank()) {
            throw new IllegalArgumentException("Username is required");
        }

        return userName.trim().toLowerCase(Locale.ROOT);
    }


    // ====================================================
    // RESERVE USERNAME
    // ====================================================

    /*
     * Signup is a two-phase process: reserve the username first,
     * then build and save the actual account. Reserving it in the
     * shared UsernameRegistry (with a unique index) BEFORE touching
     * the User/Worker/Admin collections is what stops two people
     * signing up with the same username at the same moment — a
     * per-collection "does this exist" check alone can't catch a
     * race between two simultaneous signups, since both checks
     * could pass before either save happens. If account creation
     * fails after the reservation succeeds, releaseUsername() below
     * frees it back up.
     */
    private void reserveUsername(String userName, String role) {

        String cleanUsername = cleanUsername(userName);

        // ------------------------------------------------
        // Check actual account collections
        // ------------------------------------------------

        if (userService.findByUsername(cleanUsername) != null) {
            throw new DuplicateUsernameException("Username already exists");
        }

        if (workerService.findByUsername(cleanUsername) != null) {
            throw new DuplicateUsernameException("Username already exists");
        }

        if (adminService.findByUsername(cleanUsername) != null) {
            throw new DuplicateUsernameException("Username already exists");
        }

        // ------------------------------------------------
        // Reserve globally
        // ------------------------------------------------

        UsernameRegistry registry = new UsernameRegistry();
        registry.setUserName(cleanUsername);
        registry.setRole(role);

        try {

            usernameRegistryRepository.save(registry);

        } catch (DuplicateKeyException exception) {

            // Someone else's signup won the race between the checks
            // above and this save — the unique index is the real
            // guarantee, the checks above are just a fast pre-check.
            throw new DuplicateUsernameException("Username already exists");
        }
    }


    // ====================================================
    // USER SIGNUP
    // ====================================================

    public void signupUser(UserSignupRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Signup request cannot be null");
        }

        String userName = cleanUsername(request.getUserName());

        reserveUsername(userName, "USER");

        try {

            User user = new User();

            user.setUserName(userName);
            user.setPassword(request.getPassword());
            user.setEmail(request.getEmail());
            user.setPhoneNumber(request.getPhoneNumber());
            user.setGender(request.getGender());
            user.setHouseNumber(request.getHouseNumber());
            user.setStreet(request.getStreet());
            user.setAreaName(request.getAreaName());
            user.setCity(request.getCity());
            user.setState(request.getState());
            user.setPincode(request.getPincode());
            user.setCountry(request.getCountry());
            user.setCreatedAt(LocalDateTime.now());
            user.setActive(true);

            // ------------------------------------------------
            // Location
            // ------------------------------------------------

            double[] latLong = geoCordingService.getLatLong(
                    request.getHouseNumber(),
                    request.getStreet(),
                    request.getAreaName(),
                    request.getCity(),
                    request.getState(),
                    request.getPincode(),
                    request.getCountry()
            );

            if (latLong == null || latLong.length < 2) {
                throw new IllegalArgumentException("Unable to determine location");
            }

            user.setLatitude(latLong[0]);
            user.setLongitude(latLong[1]);

            userService.saveNewUser(user);

        } catch (Exception exception) {

            releaseUsername(userName);
            throw exception;
        }
    }


    // ====================================================
    // WORKER SIGNUP
    // ====================================================

    public void signupWorker(WorkerSignupRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Signup request cannot be null");
        }

        String userName = cleanUsername(request.getUserName());

        reserveUsername(userName, "WORKER");

        try {

            Worker worker = new Worker();

            worker.setUserName(userName);
            worker.setPassword(request.getPassword());
            worker.setEmail(request.getEmail());
            worker.setPhoneNumber(request.getPhoneNumber());
            worker.setGender(request.getGender());
            worker.setProfession(request.getProfession());
            worker.setExperience(request.getExperience());
            worker.setDescription(request.getDescription());
            worker.setHouseNumber(request.getHouseNumber());
            worker.setStreet(request.getStreet());
            worker.setAreaName(request.getAreaName());
            worker.setCity(request.getCity());
            worker.setState(request.getState());
            worker.setPincode(request.getPincode());
            worker.setCountry(request.getCountry());
            worker.setCreatedAt(LocalDateTime.now());
            worker.setActive(true);

            // New workers start unavailable and unverified until an
            // admin verifies them — see AdminWorkerService.
            worker.setAvailable(false);
            worker.setVerified(false);

            worker.setCompletedJobs(0);
            worker.setAverageRating(0.0);
            worker.setTotalReviews(0);

            // ------------------------------------------------
            // Location
            // ------------------------------------------------

            double[] latLong = geoCordingService.getLatLong(
                    request.getHouseNumber(),
                    request.getStreet(),
                    request.getAreaName(),
                    request.getCity(),
                    request.getState(),
                    request.getPincode(),
                    request.getCountry()
            );

            if (latLong == null || latLong.length < 2) {
                throw new IllegalArgumentException("Unable to determine location");
            }

            worker.setLatitude(latLong[0]);
            worker.setLongitude(latLong[1]);

            workerService.saveNewWorker(worker);

        } catch (Exception exception) {

            releaseUsername(userName);
            throw exception;
        }
    }


    // ====================================================
    // ADMIN SIGNUP
    // ====================================================

    public void signupAdmin(AdminSignupRequest request) {

        if (request == null) {
            throw new IllegalArgumentException("Signup request cannot be null");
        }

        String userName = cleanUsername(request.getUserName());

        reserveUsername(userName, "ADMIN");

        try {

            Admin admin = new Admin();

            admin.setUserName(userName);
            admin.setPassword(request.getPassword());
            admin.setActive(true);

            adminService.saveNewAdmin(admin);

        } catch (Exception exception) {

            releaseUsername(userName);
            throw exception;
        }
    }


    // ====================================================
    // RELEASE USERNAME
    // ====================================================

    private void releaseUsername(String userName) {

        if (userName == null || userName.isBlank()) {
            return;
        }

        usernameRegistryRepository
                .findByUserName(userName)
                .ifPresent(usernameRegistryRepository::delete);
    }
}
