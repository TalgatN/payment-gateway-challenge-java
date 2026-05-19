package com.checkout.payment.gateway.service;

import static com.checkout.payment.gateway.enums.PaymentStatus.AUTHORIZED;
import static com.checkout.payment.gateway.enums.PaymentStatus.DECLINED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.exception.BankServiceException;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.GetPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PaymentGatewayServiceTest {

  private PaymentsRepository paymentsRepository;
  private BankClient bankClient;
  private PaymentGatewayService paymentGatewayService;

  @BeforeEach
  void setUp() {
    paymentsRepository = org.mockito.Mockito.mock(PaymentsRepository.class);
    bankClient = org.mockito.Mockito.mock(BankClient.class);
    paymentGatewayService = new PaymentGatewayService(paymentsRepository, bankClient);
  }

  @Test
  void processPaymentStoresAndReturnsAuthorizedPayment() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877", "gbp");

    when(bankClient.processPayment(request)).thenReturn(AUTHORIZED);
    when(paymentsRepository.add(any(PostPaymentResponse.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    PostPaymentResponse response = paymentGatewayService.processPayment(request);

    assertNotNull(response.getId());
    assertEquals(AUTHORIZED, response.getStatus());
    assertEquals("8877", response.getCardNumberLastFour());
    assertEquals(12, response.getExpiryMonth());
    assertEquals(2030, response.getExpiryYear());
    assertEquals("GBP", response.getCurrency());
    assertEquals(100, response.getAmount());

    verify(bankClient).processPayment(request);
    verify(paymentsRepository).add(any(PostPaymentResponse.class));
  }

  @Test
  void processPaymentStoresAndReturnsDeclinedPayment() {
    PostPaymentRequest request = createPaymentRequest("2222405343248876", "GBP");

    when(bankClient.processPayment(request)).thenReturn(DECLINED);
    when(paymentsRepository.add(any(PostPaymentResponse.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    PostPaymentResponse response = paymentGatewayService.processPayment(request);

    assertNotNull(response.getId());
    assertEquals(DECLINED, response.getStatus());
    assertEquals("8876", response.getCardNumberLastFour());
    assertEquals("GBP", response.getCurrency());

    verify(bankClient).processPayment(request);
    verify(paymentsRepository).add(any(PostPaymentResponse.class));
  }

  @Test
  void processPaymentStoresOnlyRequiredPaymentDetails() {
    PostPaymentRequest request = createPaymentRequest("2222405343240007", "USD");

    when(bankClient.processPayment(request)).thenReturn(AUTHORIZED);
    when(paymentsRepository.add(any(PostPaymentResponse.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    paymentGatewayService.processPayment(request);

    ArgumentCaptor<PostPaymentResponse> captor = ArgumentCaptor.forClass(PostPaymentResponse.class);
    verify(paymentsRepository).add(captor.capture());

    PostPaymentResponse storedPayment = captor.getValue();

    assertEquals("0007", storedPayment.getCardNumberLastFour());
    assertEquals("USD", storedPayment.getCurrency());
    assertEquals(AUTHORIZED, storedPayment.getStatus());
    assertEquals(100, storedPayment.getAmount());
  }

  @Test
  void processPaymentDoesNotStorePaymentWhenBankClientFails() {
    PostPaymentRequest request = createPaymentRequest("2222405343248870", "GBP");

    when(bankClient.processPayment(request))
        .thenThrow(new BankServiceException("Acquiring bank is unavailable"));

    assertThrows(BankServiceException.class, () -> paymentGatewayService.processPayment(request));

    verify(bankClient).processPayment(request);
    verify(paymentsRepository, never()).add(any(PostPaymentResponse.class));
  }

  @Test
  void getPaymentByIdReturnsMappedGetPaymentResponse() {
    UUID paymentId = UUID.randomUUID();
    PostPaymentResponse storedPayment = createStoredPayment(paymentId);

    when(paymentsRepository.get(paymentId)).thenReturn(Optional.of(storedPayment));

    GetPaymentResponse response = paymentGatewayService.getPaymentById(paymentId);

    assertEquals(paymentId, response.getId());
    assertEquals(AUTHORIZED, response.getStatus());
    assertEquals("8877", response.getCardNumberLastFour());
    assertEquals(12, response.getExpiryMonth());
    assertEquals(2030, response.getExpiryYear());
    assertEquals("GBP", response.getCurrency());
    assertEquals(100, response.getAmount());

    verify(paymentsRepository).get(paymentId);
  }

  @Test
  void getPaymentByIdThrowsExceptionWhenPaymentDoesNotExist() {
    UUID paymentId = UUID.randomUUID();

    when(paymentsRepository.get(paymentId)).thenReturn(Optional.empty());

    EventProcessingException exception = assertThrows(
        EventProcessingException.class,
        () -> paymentGatewayService.getPaymentById(paymentId)
    );

    assertEquals("Payment not found", exception.getMessage());
    verify(paymentsRepository).get(paymentId);
  }

  private PostPaymentRequest createPaymentRequest(String cardNumber, String currency) {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(cardNumber);
    request.setExpiryMonth(12);
    request.setExpiryYear(2030);
    request.setCurrency(currency);
    request.setAmount(100);
    request.setCvv("123");
    return request;
  }

  private PostPaymentResponse createStoredPayment(UUID paymentId) {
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