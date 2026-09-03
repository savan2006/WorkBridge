package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentRiskResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminPaymentRiskAnalyticsServiceTest {

    @Mock
    private ServiceRequestRepository
            serviceRequestRepository;


    @InjectMocks
    private AdminPaymentRiskAnalyticsService
            adminPaymentRiskAnalyticsService;


    // ====================================================
    // NO PAYMENTS
    // ====================================================

    @Test
    void shouldReturnZeroWhenNoRequestsExist() {

        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of()
        );


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                0L,
                response.getFailedPayments()
        );


        assertEquals(
                0L,
                response.getSuspiciousPayments()
        );


        assertEquals(
                0L,
                response.getDuplicatePayments()
        );
    }


    // ====================================================
    // FAILED PAYMENTS
    // ====================================================

    @Test
    void shouldCountFailedPayments() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setPaymentStatus(
                "FAILED"
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setPaymentStatus(
                "FAILED"
        );


        ServiceRequest request3 =
                new ServiceRequest();

        request3.setPaymentStatus(
                "SUCCESS"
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


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                2L,
                response.getFailedPayments()
        );
    }


    // ====================================================
    // DUPLICATE PAYMENT ID
    // ====================================================

    @Test
    void shouldCountDuplicatePaymentIds() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setPaymentStatus(
                "SUCCESS"
        );

        request1.setPaymentId(
                "payment-123"
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setPaymentStatus(
                "SUCCESS"
        );

        request2.setPaymentId(
                "payment-123"
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request1,
                        request2
                )
        );


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                1L,
                response.getDuplicatePayments()
        );
    }


    // ====================================================
    // DUPLICATE ORDER ID
    // ====================================================

    @Test
    void shouldCountDuplicateOrderIds() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setOrderId(
                "order-123"
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setOrderId(
                "order-123"
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request1,
                        request2
                )
        );


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                1L,
                response.getDuplicatePayments()
        );
    }


    // ====================================================
    // UNIQUE PAYMENT IDS
    // ====================================================

    @Test
    void shouldNotCountUniquePaymentIdsAsDuplicates() {

        ServiceRequest request1 =
                new ServiceRequest();

        request1.setPaymentId(
                "payment-1"
        );


        ServiceRequest request2 =
                new ServiceRequest();

        request2.setPaymentId(
                "payment-2"
        );


        ServiceRequest request3 =
                new ServiceRequest();

        request3.setPaymentId(
                "payment-3"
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


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                0L,
                response.getDuplicatePayments()
        );
    }


    // ====================================================
    // FAILED PAYMENT + PAYMENT ID
    // ====================================================

    @Test
    void shouldDetectSuspiciousFailedPaymentWithPaymentId() {

        ServiceRequest request =
                new ServiceRequest();


        request.setPaymentStatus(
                "FAILED"
        );


        request.setPaymentId(
                "payment-123"
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request
                )
        );


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                1L,
                response.getFailedPayments()
        );


        assertEquals(
                1L,
                response.getSuspiciousPayments()
        );
    }
}