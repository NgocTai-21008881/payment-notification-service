package com.foodordering.payment.service;

import com.foodordering.payment.client.OrderServiceClient;
import com.foodordering.payment.dto.PaymentRequest;
import com.foodordering.payment.dto.PaymentResponse;
import com.foodordering.payment.dto.UpdateOrderStatusRequest;
import com.foodordering.payment.entity.Payment;
import com.foodordering.payment.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Service xử lý thanh toán
 * - Nhận yêu cầu thanh toán
 * - Lưu vào database
 * - Cập nhật trạng thái Order Service
 * - Gửi thông báo
 */
@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderServiceClient orderServiceClient;
    private final NotificationService notificationService;

    /**
     * Xử lý yêu cầu thanh toán
     * 1. Lưu log thanh toán
     * 2. Gọi Order Service cập nhật status -> PAID
     * 3. Gọi NotificationService để báo tin
     */
    public PaymentResponse processPayment(PaymentRequest paymentRequest) throws Exception {
        log.info("📝 Bắt đầu xử lý thanh toán cho đơn hàng [{}]", paymentRequest.getOrderId());

        // 1. Tạo và lưu Payment entity
        Payment payment = Payment.builder()
                .orderId(paymentRequest.getOrderId())
                .amount(paymentRequest.getAmount())
                .method(paymentRequest.getPaymentMethod())
                .status("SUCCESS")
                .paymentTime(LocalDateTime.now())
                .notes(paymentRequest.getNotes())
                .build();

        Payment savedPayment = paymentRepository.save(payment);
        log.info("✓ Đã lưu log thanh toán (ID: {}) vào database", savedPayment.getId());

        // 2. Gọi Order Service cập nhật trạng thái
        try {
            UpdateOrderStatusRequest updateRequest = UpdateOrderStatusRequest.builder()
                    .status("PAID")
                    .build();
            orderServiceClient.updateOrderStatus(paymentRequest.getOrderId(), updateRequest);
            log.info("✓ Đã cập nhật Order Service - trạng thái thành PAID");
        } catch (Exception e) {
            log.warn("⚠️ Lỗi gọi Order Service (bỏ qua): {}", e.getMessage());
        }

        // 3. Gọi NotificationService để báo tin
        String message = String.format(
                "Đơn hàng [%d] đã thanh toán thành công: %.0f VNĐ via %s",
                paymentRequest.getOrderId(),
                paymentRequest.getAmount(),
                paymentRequest.getPaymentMethod().getDescription()
        );
        notificationService.sendNotification(message);

        log.info("✅ Thanh toán hoàn tất!");
        return convertToResponse(savedPayment);
    }

    /**
     * Convert Payment entity sang DTO
     */
    private PaymentResponse convertToResponse(Payment payment) {
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(payment.getOrderId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getMethod())
                .status(payment.getStatus())
                .paymentTime(payment.getPaymentTime())
                .notes(payment.getNotes())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
