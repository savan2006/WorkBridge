package net.workBridge.WorkBridge.service.analytics.admin;

import net.workBridge.WorkBridge.dto.analytics.admin.AdminPaymentRiskResponse;
import net.workBridge.WorkBridge.entity.payment.Payment;
import net.workBridge.WorkBridge.entity.payment.enums.PaymentStatus;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.repository.payment.PaymentRepository;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

/*
 * NOTE ON THIS TEST FILE'S HISTORY:
 *
 * The version of this test that shipped before it was fixed mocked
 * ServiceRequest.paymentStatus == "FAILED" directly and asserted the
 * service counted it as a failed payment. That matched the
 * implementation at the time, but the implementation was wrong: a
 * failed Razorpay payment never actually writes "FAILED" to
 * ServiceRequest.paymentStatus anywhere in the real code path — only
 * to the separate Payment document's own status field (see
 * AdminPaymentRiskAnalyticsService for the full explanation). That
 * meant this dashboard metric was permanently zero in production
 * despite this test passing. A passing test asserting the wrong
 * behavior is worse than no test — this rewrite mocks
 * PaymentRepository instead, matching what the fixed implementation
 * actually reads.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class AdminPaymentRiskAnalyticsServiceTest {

    @Mock
    private ServiceRequestRepository
            serviceRequestRepository;


    @Mock
    private PaymentRepository
            paymentRepository;


    private AdminPaymentRiskAnalyticsService
            adminPaymentRiskAnalyticsService;


    @org.junit.jupiter.api.BeforeEach
    void setUp() {

        adminPaymentRiskAnalyticsService =
                new AdminPaymentRiskAnalyticsService();

        org.springframework.test.util.ReflectionTestUtils.setField(
                adminPaymentRiskAnalyticsService,
                "serviceRequestRepository",
                serviceRequestRepository
        );

        org.springframework.test.util.ReflectionTestUtils.setField(
                adminPaymentRiskAnalyticsService,
                "paymentRepository",
                paymentRepository
        );

        // Default for every test unless overridden — most tests here
        // only care about one side of the response (failed vs
        // duplicate vs suspicious), so this keeps each test focused
        // on what it's actually asserting.
        lenient().when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of()
        );

        lenient().when(
                paymentRepository.findByStatus(
                        PaymentStatus.FAILED.name()
                )
        ).thenReturn(
                List.of()
        );
    }


    // ====================================================
    // NO PAYMENTS
    // ====================================================

    @Test
    void shouldReturnZeroWhenNoRequestsExist() {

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
    // FAILED PAYMENTS — sourced from the Payment collection,
    // not ServiceRequest.paymentStatus
    // ====================================================

    @Test
    void shouldCountFailedPayments() {

        Payment failedPayment1 =
                new Payment();

        failedPayment1.setStatus(
                PaymentStatus.FAILED
        );


        Payment failedPayment2 =
                new Payment();

        failedPayment2.setStatus(
                PaymentStatus.FAILED
        );


        when(
                paymentRepository.findByStatus(
                        PaymentStatus.FAILED.name()
                )
        ).thenReturn(
                List.of(
                        failedPayment1,
                        failedPayment2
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
    // FAILED PAYMENT + PAYMENT ID -> SUSPICIOUS
    // ====================================================

    @Test
    void shouldDetectSuspiciousFailedPaymentWithPaymentId() {

        ObjectId requestId =
                new ObjectId();


        ServiceRequest request =
                new ServiceRequest();

        request.setId(
                requestId
        );

        request.setPaymentId(
                "payment-123"
        );


        Payment failedPayment =
                new Payment();

        failedPayment.setStatus(
                PaymentStatus.FAILED
        );

        failedPayment.setServiceRequestId(
                requestId
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request
                )
        );

        when(
                paymentRepository.findByStatus(
                        PaymentStatus.FAILED.name()
                )
        ).thenReturn(
                List.of(
                        failedPayment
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


    // ====================================================
    // FAILED PAYMENT WITHOUT A REQUEST-SIDE PAYMENT ID ->
    // NOT SUSPICIOUS
    //
    // A request that never got as far as creating a real
    // payment attempt isn't a risk signal on its own — see
    // the comment in isSuspiciousPayment().
    // ====================================================

    @Test
    void shouldNotFlagFailedPaymentWithoutPaymentIdAsSuspicious() {

        ObjectId requestId =
                new ObjectId();


        ServiceRequest request =
                new ServiceRequest();

        request.setId(
                requestId
        );

        // Deliberately no paymentId set.


        Payment failedPayment =
                new Payment();

        failedPayment.setStatus(
                PaymentStatus.FAILED
        );

        failedPayment.setServiceRequestId(
                requestId
        );


        when(
                serviceRequestRepository.findAll()
        ).thenReturn(
                List.of(
                        request
                )
        );

        when(
                paymentRepository.findByStatus(
                        PaymentStatus.FAILED.name()
                )
        ).thenReturn(
                List.of(
                        failedPayment
                )
        );


        AdminPaymentRiskResponse response =
                adminPaymentRiskAnalyticsService
                        .getPaymentRiskAnalytics();


        assertEquals(
                0L,
                response.getSuspiciousPayments()
        );
    }


    // ====================================================
    // NEGATIVE FINAL PRICE -> SUSPICIOUS
    // ====================================================

    @Test
    void shouldDetectSuspiciousNegativeFinalPrice() {

        ServiceRequest request =
                new ServiceRequest();

        request.setFinalPrice(
                -50.0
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
                response.getSuspiciousPayments()
        );
    }
}
