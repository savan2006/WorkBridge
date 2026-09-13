package net.workBridge.WorkBridge.service.admin;

import net.workBridge.WorkBridge.dto.payment.PaymentResponse;
import net.workBridge.WorkBridge.entity.request.ServiceRequest;
import net.workBridge.WorkBridge.exception.common.ResourceNotFoundException;
import net.workBridge.WorkBridge.repository.request.ServiceRequestRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class AdminPaymentService {

    @Autowired
    private ServiceRequestRepository serviceRequestRepository;


    // ====================================================
    // TOTAL PLATFORM EARNINGS
    // ====================================================

    public Double totalPlatformEarnings() {

        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByPaymentStatus("SUCCESS");

        double total = 0.0;

        for (ServiceRequest request : requests) {

            if (request.getPlatformCharge() == null) {
                continue;
            }

            if (request.getPlatformCharge() < 0) {
                continue;
            }

            total += request.getPlatformCharge();
        }

        return net.workBridge.WorkBridge.util.MathUtils.round2(
                total
        );
    }


    // ====================================================
    // PAYMENT HISTORY
    // ====================================================

    public List<PaymentResponse> paymentHistory() {

        List<ServiceRequest> requests =
                serviceRequestRepository
                        .findByPaymentStatus("SUCCESS");

        List<PaymentResponse> response =
                new ArrayList<>();

        for (ServiceRequest request : requests) {

            if (request.getId() == null) {
                continue;
            }

            PaymentResponse payment =
                    new PaymentResponse();

            payment.setRequestId(
                    request.getId().toHexString()
            );

            payment.setUserName(
                    request.getUserName()
            );

            payment.setWorkerName(
                    request.getWorkerName()
            );

            payment.setWorkerPrice(
                    request.getWorkerPrice()
            );

            payment.setPlatformCharge(
                    request.getPlatformCharge()
            );

            payment.setFinalPrice(
                    request.getFinalPrice()
            );

            payment.setPaymentId(
                    request.getPaymentId()
            );

            payment.setOrderId(
                    request.getOrderId()
            );

            payment.setPaymentStatus(
                    request.getPaymentStatus()
            );

            if (request.getCompletedAt() != null) {

                payment.setCompletedAt(
                        request.getCompletedAt()
                                .toString()
                );
            }

            response.add(payment);
        }

        return response;
    }
}
