package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.util.MathUtils;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPlatformGrowthResponse;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class AdminPlatformGrowthAnalyticsService {

    @Autowired
    private UserRepository userRepository;


    // ----------------------------------------------------
    // Platform Growth Analytics
    // ----------------------------------------------------

    public AdminPlatformGrowthResponse getPlatformGrowthAnalytics() {

        AdminPlatformGrowthResponse response =
                new AdminPlatformGrowthResponse();

        List<User> users =
                userRepository.findAll();

        LocalDate today =
                LocalDate.now();


        // ------------------------------------------------
        // Current Month
        // ------------------------------------------------

        LocalDate currentMonthStart =
                today.withDayOfMonth(1);

        LocalDate nextMonthStart =
                currentMonthStart.plusMonths(1);


        // ------------------------------------------------
        // Previous Month
        // ------------------------------------------------

        LocalDate previousMonthStart =
                currentMonthStart.minusMonths(1);


        // ------------------------------------------------
        // Current Year
        // ------------------------------------------------

        LocalDate currentYearStart =
                today.withDayOfYear(1);

        LocalDate nextYearStart =
                currentYearStart.plusYears(1);


        // ------------------------------------------------
        // Previous Year
        // ------------------------------------------------

        LocalDate previousYearStart =
                currentYearStart.minusYears(1);


        long currentMonthUsers = 0;

        long previousMonthUsers = 0;

        long currentYearUsers = 0;

        long previousYearUsers = 0;


        // ------------------------------------------------
        // Process Users
        // ------------------------------------------------

        for (User user : users) {

            if (user.getCreatedAt() == null) {
                continue;
            }

            LocalDate createdDate =
                    user.getCreatedAt()
                            .toLocalDate();


            // --------------------------------------------
            // Current Month
            // --------------------------------------------

            if (!createdDate.isBefore(currentMonthStart) &&
                    createdDate.isBefore(nextMonthStart)) {

                currentMonthUsers++;

            }


            // --------------------------------------------
            // Previous Month
            // --------------------------------------------

            if (!createdDate.isBefore(previousMonthStart) &&
                    createdDate.isBefore(currentMonthStart)) {

                previousMonthUsers++;

            }


            // --------------------------------------------
            // Current Year
            // --------------------------------------------

            if (!createdDate.isBefore(currentYearStart) &&
                    createdDate.isBefore(nextYearStart)) {

                currentYearUsers++;

            }


            // --------------------------------------------
            // Previous Year
            // --------------------------------------------

            if (!createdDate.isBefore(previousYearStart) &&
                    createdDate.isBefore(currentYearStart)) {

                previousYearUsers++;

            }

        }


        // ------------------------------------------------
        // Monthly Growth
        // ------------------------------------------------

        double monthlyGrowth =
                calculateGrowthPercentage(
                        previousMonthUsers,
                        currentMonthUsers
                );


        // ------------------------------------------------
        // Yearly Growth
        // ------------------------------------------------

        double yearlyGrowth =
                calculateGrowthPercentage(
                        previousYearUsers,
                        currentYearUsers
                );


        // ------------------------------------------------
        // Overall Growth
        // ------------------------------------------------

        /*
         * Overall platform growth is represented by the
         * current monthly growth.
         *
         * This gives the admin a simple overall growth
         * indicator based on the latest available period.
         */

        double overallGrowthPercentage =
                monthlyGrowth;


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setOverallGrowthPercentage(
                round(overallGrowthPercentage)
        );

        response.setMonthlyGrowth(
                round(monthlyGrowth)
        );

        response.setYearlyGrowth(
                round(yearlyGrowth)
        );

        return response;

    }


    // ----------------------------------------------------
    // Calculate Growth Percentage
    // ----------------------------------------------------

    private double calculateGrowthPercentage(
            long previousValue,
            long currentValue
    ) {

        // No previous data
        if (previousValue == 0) {

            if (currentValue == 0) {
                return 0.0;
            }

            return 100.0;
        }


        return (
                (currentValue - previousValue)
                        * 100.0
                        / previousValue
        );

    }


    // ----------------------------------------------------
    // Round
    // ----------------------------------------------------

    private Double round(
            Double value
    ) {

        return MathUtils.round2(
                value
        );

    }

}
