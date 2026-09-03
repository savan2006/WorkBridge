package net.workBridge.WorkBridge.dto.analytics.admin;

import lombok.Data;

import java.util.List;

@Data
public class AdminGeographyResponse {

    private List<LocationData> topCities;

    private List<LocationData> topStates;

    private List<LocationData> mostActiveLocations;


    // ----------------------------------------------------
    // Location Data
    // ----------------------------------------------------

    @Data
    public static class LocationData {

        private String location;

        private Long count;

        public LocationData(
                String location,
                Long count
        ) {

            this.location = location;
            this.count = count;

        }

    }

}
