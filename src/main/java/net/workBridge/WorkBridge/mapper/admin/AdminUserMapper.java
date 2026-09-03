package net.workBridge.WorkBridge.mapper.admin;

import net.workBridge.WorkBridge.dto.admin.AdminUserResponse;
import net.workBridge.WorkBridge.entity.user.User;
import org.springframework.stereotype.Component;

@Component
public class AdminUserMapper {

    public AdminUserResponse convertToResponse(
        User user
        ) {
    
    AdminUserResponse response =
            new AdminUserResponse();
    
    
    if (user.getId() != null) {
    
        response.setId(
                user.getId()
                        .toHexString()
        );
    }
    
    
    response.setUserName(
            user.getUserName()
    );
    
    response.setEmail(
            user.getEmail()
    );
    
    response.setGender(
            user.getGender()
    );
    
    response.setHouseNumber(
            user.getHouseNumber()
    );
    
    response.setStreet(
            user.getStreet()
    );
    
    response.setAreaName(
            user.getAreaName()
    );
    
    response.setCity(
            user.getCity()
    );
    
    response.setState(
            user.getState()
    );
    
    response.setPincode(
            user.getPincode()
    );
    
    response.setCountry(
            user.getCountry()
    );
    
    response.setLatitude(
            user.getLatitude()
    );
    
    response.setLongitude(
            user.getLongitude()
    );
    
    
    return response;
        }
}
