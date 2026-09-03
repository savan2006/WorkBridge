package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPricingAnalyticsResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminPricingAnalyticsServiceTest {

    @Mock
    private ServiceRequestRepository
            serviceRequestRepository;


    @InjectMocks
    private AdminPricingAnalyticsService
            adminPricingAnalyticsService;


    @BeforeEach
    void setUp() {

    }


    // ====================================================
    // NORMAL PRICES
    // ====================================================

    @Test
    void shouldCalculatePricingStatistics() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setFinalPrice(
                100.00
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setFinalPrice(
                200.00
        );


        ServiceRequest request3 =
                new ServiceRequest();

        request3.setFinalPrice(
                300.00
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request1,
                        request2,
                        request3
                )
        );


        AdminPricingAnalyticsResponse response =
                adminPricingAnalyticsService
                        .getPricingAnalytics();


        assertEquals(
                200.00,
                response.getAverageServicePrice()
        );


        assertEquals(
                300.00,
                response.getHighestServicePrice()
        );


        assertEquals(
                100.00,
                response.getLowestServicePrice()
        );
    }


    // ====================================================
    // NULL PRICE
    // ====================================================

    @Test
    void shouldIgnoreNullPrices() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setFinalPrice(
                null
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setFinalPrice(
                500.00
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request1,
                        request2
                )
        );


        AdminPricingAnalyticsResponse response =
                adminPricingAnalyticsService
                        .getPricingAnalytics();


        assertEquals(
                500.00,
                response.getAverageServicePrice()
        );


        assertEquals(
                500.00,
                response.getHighestServicePrice()
        );


        assertEquals(
                500.00,
                response.getLowestServicePrice()
        );
    }


    // ====================================================
    // INVALID PRICES
    // ====================================================

    @Test
    void shouldIgnoreNegativeAndNonFinitePrices() {

        ServiceRequest negative =
                new ServiceRequest();

        negative.setFinalPrice(
                -100.00
        );


        ServiceRequest nan =
                new ServiceRequest();

        nan.setFinalPrice(
                Double.NaN
        );


        ServiceRequest positiveInfinity =
                new ServiceRequest();

        positiveInfinity.setFinalPrice(
                Double.POSITIVE_INFINITY
        );


        ServiceRequest valid =
                new ServiceRequest();

        valid.setFinalPrice(
                250.00
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        negative,
                        nan,
                        positiveInfinity,
                        valid
                )
        );


        AdminPricingAnalyticsResponse response =
                adminPricingAnalyticsService
                        .getPricingAnalytics();


        assertEquals(
                250.00,
                response.getAverageServicePrice()
        );


        assertEquals(
                250.00,
                response.getHighestServicePrice()
        );


        assertEquals(
                250.00,
                response.getLowestServicePrice()
        );
    }


    // ====================================================
    // ONLY INVALID PRICES
    // ====================================================

    @Test
    void shouldReturnZeroWhenNoValidPricesExist() {

        ServiceRequest negative =
                new ServiceRequest();

        negative.setFinalPrice(
                -10.00
        );


        ServiceRequest nan =
                new ServiceRequest();

        nan.setFinalPrice(
                Double.NaN
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        negative,
                        nan
                )
        );


        AdminPricingAnalyticsResponse response =
                adminPricingAnalyticsService
                        .getPricingAnalytics();


        assertEquals(
                0.0,
                response.getAverageServicePrice()
        );


        assertEquals(
                0.0,
                response.getHighestServicePrice()
        );


        assertEquals(
                0.0,
                response.getLowestServicePrice()
        );
    }


    // ====================================================
    // EMPTY DATABASE
    // ====================================================

    @Test
    void shouldReturnZeroWhenNoRequestsExist() {

        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of()
        );


        AdminPricingAnalyticsResponse response =
                adminPricingAnalyticsService
                        .getPricingAnalytics();


        assertEquals(
                0.0,
                response.getAverageServicePrice()
        );


        assertEquals(
                0.0,
                response.getHighestServicePrice()
        );


        assertEquals(
                0.0,
                response.getLowestServicePrice()
        );
    }
}