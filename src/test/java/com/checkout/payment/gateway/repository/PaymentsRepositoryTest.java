package com.checkout.payment.gateway.repository;

import static com.checkout.payment.gateway.enums.PaymentStatus.AUTHORIZED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkout.payment.gateway.model.PostPaymentResponse;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PaymentsRepositoryTest {

  private PaymentsRepository paymentsRepository;

  @BeforeEach
  void setUp() {
    paymentsRepository = new PaymentsRepository();
  }

  @Test
  void addStoresPaymentAndGetReturnsItById() {
    UUID paymentId = UUID.randomUUID();
    PostPaymentResponse payment = createPayment(paymentId);

    paymentsRepository.add(payment);

    Optional<PostPaymentResponse> result = paymentsRepository.get(paymentId);

    assertTrue(result.isPresent());
    assertEquals(paymentId, result.get().getId());
    assertEquals(AUTHORIZED, result.get().getStatus());
    assertEquals("8877", result.get().getCardNumberLastFour());
    assertEquals(12, result.get().getExpiryMonth());
    assertEquals(2030, result.get().getExpiryYear());
    assertEquals("GBP", result.get().getCurrency());
    assertEquals(100, result.get().getAmount());
  }

  @Test
  void getReturnsEmptyWhenPaymentDoesNotExist() {
    Optional<PostPaymentResponse> result = paymentsRepository.get(UUID.randomUUID());

    assertTrue(result.isEmpty());
  }

  private PostPaymentResponse createPayment(UUID paymentId) {
    PostPaymentResponse payment = new PostPaymentResponse();
    payment.setId(paymentId);
    payment.setStatus(AUTHORIZED);
    payment.setCardNumberLastFour("8877");
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2030);
    payment.setCurrency("GBP");
    payment.setAmount(100);
    return payment;
  }
}