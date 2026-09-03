package net.workBridge.WorkBridge.mapper.admin;

import net.workBridge.WorkBridge.dto.admin.AdminWorkerResponse;
import net.workBridge.WorkBridge.entity.worker.Worker;
import org.springframework.stereotype.Component;

@Component
public class AdminWorkerMapper {

    public AdminWorkerResponse convert(
            Worker worker
    ) {

        AdminWorkerResponse response =
                new AdminWorkerResponse();


        if (worker.getId() != null) {

            response.setId(
                    worker.getId()
                            .toHexString()
            );
        }


        response.setUserName(
                worker.getUserName()
        );

        response.setEmail(
                worker.getEmail()
        );

        response.setProfession(
                worker.getProfession()
        );

        response.setGender(
                worker.getGender()
        );

        response.setHouseNumber(
                worker.getHouseNumber()
        );

        response.setStreet(
                worker.getStreet()
        );

        response.setAreaName(
                worker.getAreaName()
        );

        response.setCity(
                worker.getCity()
        );

        response.setState(
                worker.getState()
        );

        response.setPincode(
                worker.getPincode()
        );

        response.setCountry(
                worker.getCountry()
        );

        response.setLatitude(
                worker.getLatitude()
        );

        response.setLongitude(
                worker.getLongitude()
        );

        response.setAvailable(
                worker.isActive() &&
                        worker.isVerified() &&
                        worker.isAvailable()
        );


        response.setAverageRating(
                worker.getAverageRating() == null
                        ? 0.0
                        : worker.getAverageRating()
        );


        response.setTotalCompletedJobs(
                worker.getCompletedJobs() == null
                        ? 0L
                        : worker.getCompletedJobs()
                        .longValue()
        );


        return response;
    }
}
