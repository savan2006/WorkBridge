package net.workBridge.WorkBridge.service.location;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class FindDistanceTests {

    @Autowired
    private FindDistance findDistance;

    @Test
    public void findDistanceTest(){
        Double distance = findDistance.getDistance(40.7128, 74.0060, 34.0522, 118.2437);
        System.out.println(distance);
    }
}
