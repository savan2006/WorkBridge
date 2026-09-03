package net.workBridge.WorkBridge.service.location;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Arrays;

@SpringBootTest
public class GeoCordingServiceTests {

    @Autowired
    private GeoCordingService geoCordingService;

    @Test
    public void testGeoCordingService() {
        String address = "123, MG Road, Bandra West, Mumbai, Maharashtra, 400050, India";
//        double[] latLong = geoCordingService.getLatLong(address);
//        System.out.println(Arrays.toString(latLong));
    }

}
