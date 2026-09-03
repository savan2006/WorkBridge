package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminGeographyResponse;
import net.workBridge.WorkBridge.entity.user.User;
import net.workBridge.WorkBridge.entity.worker.Worker;
import net.workBridge.WorkBridge.repository.user.UserRepository;
import net.workBridge.WorkBridge.repository.worker.WorkerRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminGeographyAnalyticsService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private WorkerRepository workerRepository;


    // ----------------------------------------------------
    // Geography Analytics
    // ----------------------------------------------------

    public AdminGeographyResponse getGeographyAnalytics() {

        AdminGeographyResponse response =
                new AdminGeographyResponse();


        Map<String, Long> cityCounts =
                new HashMap<>();

        Map<String, Long> stateCounts =
                new HashMap<>();

        Map<String, Long> locationCounts =
                new HashMap<>();


        // ------------------------------------------------
        // Users
        // ------------------------------------------------

        List<User> users =
                userRepository.findAll();

        for (User user : users) {

            addCity(
                    cityCounts,
                    user.getCity()
            );

            addState(
                    stateCounts,
                    user.getState()
            );

            addLocation(
                    locationCounts,
                    user.getCity(),
                    user.getState()
            );

        }


        // ------------------------------------------------
        // Workers
        // ------------------------------------------------

        List<Worker> workers =
                workerRepository.findAll();

        for (Worker worker : workers) {

            addCity(
                    cityCounts,
                    worker.getCity()
            );

            addState(
                    stateCounts,
                    worker.getState()
            );

            addLocation(
                    locationCounts,
                    worker.getCity(),
                    worker.getState()
            );

        }


        // ------------------------------------------------
        // Response
        // ------------------------------------------------

        response.setTopCities(
                sortAndLimit(cityCounts)
        );

        response.setTopStates(
                sortAndLimit(stateCounts)
        );

        response.setMostActiveLocations(
                sortAndLimit(locationCounts)
        );

        return response;

    }


    // ----------------------------------------------------
    // Add City
    // ----------------------------------------------------

    private void addCity(
            Map<String, Long> map,
            String city
    ) {

        if (city == null ||
                city.trim().isEmpty()) {

            return;

        }

        String value =
                city.trim();

        map.put(
                value,
                map.getOrDefault(value, 0L) + 1
        );

    }


    // ----------------------------------------------------
    // Add State
    // ----------------------------------------------------

    private void addState(
            Map<String, Long> map,
            String state
    ) {

        if (state == null ||
                state.trim().isEmpty()) {

            return;

        }

        String value =
                state.trim();

        map.put(
                value,
                map.getOrDefault(value, 0L) + 1
        );

    }


    // ----------------------------------------------------
    // Add Location
    // ----------------------------------------------------

    private void addLocation(
            Map<String, Long> map,
            String city,
            String state
    ) {

        if (city == null ||
                city.trim().isEmpty()) {

            return;

        }

        String location;

        if (state == null ||
                state.trim().isEmpty()) {

            location =
                    city.trim();

        } else {

            location =
                    city.trim()
                            + ", "
                            + state.trim();

        }

        map.put(
                location,
                map.getOrDefault(location, 0L) + 1
        );

    }


    // ----------------------------------------------------
    // Sort & Limit
    // ----------------------------------------------------

    private List<AdminGeographyResponse.LocationData>
    sortAndLimit(
            Map<String, Long> map
    ) {

        List<AdminGeographyResponse.LocationData>
                response =
                new ArrayList<>();


        for (Map.Entry<String, Long> entry :
                map.entrySet()) {

            response.add(

                    new AdminGeographyResponse.LocationData(
                            entry.getKey(),
                            entry.getValue()
                    )

            );

        }


        response.sort(

                Comparator
                        .comparing(
                                AdminGeographyResponse.LocationData
                                        ::getCount
                        )
                        .reversed()

                        .thenComparing(
                                AdminGeographyResponse.LocationData
                                        ::getLocation
                        )

        );


        if (response.size() > 10) {

            return response.subList(
                    0,
                    10
            );

        }

        return response;

    }

}
