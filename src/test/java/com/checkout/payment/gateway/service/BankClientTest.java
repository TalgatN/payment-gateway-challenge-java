package com.checkout.payment.gateway.service;

import static com.checkout.payment.gateway.enums.PaymentStatus.AUTHORIZED;
import static com.checkout.payment.gateway.enums.PaymentStatus.DECLINED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.checkout.payment.gateway.exception.BankServiceException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

class BankClientTest {

  private static final String BANK_SERVICE_URL = "http://localhost:8080/payments";

  private RestTemplate restTemplate;
  private BankClient bankClient;

  @BeforeEach
  void setUp() {
    restTemplate = org.mockito.Mockito.mock(RestTemplate.class);
    bankClient = new BankClient(restTemplate, BANK_SERVICE_URL);
  }

  @Test
  void processPaymentReturnsAuthorizedWhenBankAuthorizesPayment() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877");

    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(true);
    bankResponse.setAuthorizationCode("auth-code-123");

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    assertEquals(AUTHORIZED, bankClient.processPayment(request));
  }

  @Test
  void processPaymentReturnsDeclinedWhenBankDoesNotAuthorizePayment() {
    PostPaymentRequest request = createPaymentRequest("2222405343248876");

    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(false);

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    assertEquals(DECLINED, bankClient.processPayment(request));
  }

  @Test
  void processPaymentSendsExpectedRequestToBankSimulator() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877");

    BankPaymentResponse bankResponse = new BankPaymentResponse();
    bankResponse.setAuthorized(true);

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(bankResponse));

    bankClient.processPayment(request);

    ArgumentCaptor<BankPaymentRequest> captor = ArgumentCaptor.forClass(BankPaymentRequest.class);

    verify(restTemplate).postForEntity(
        eq(BANK_SERVICE_URL),
        captor.capture(),
        eq(BankPaymentResponse.class)
    );

    BankPaymentRequest bankRequest = captor.getValue();

    assertEquals("2222405343248877", bankRequest.getCardNumber());
    assertEquals("12/2030", bankRequest.getExpiryDate());
    assertEquals("GBP", bankRequest.getCurrency());
    assertEquals(100, bankRequest.getAmount());
    assertEquals("123", bankRequest.getCvv());
  }

  @Test
  void processPaymentThrowsBankServiceExceptionWhenBankReturnsServerError() {
    PostPaymentRequest request = createPaymentRequest("2222405343248870");

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenThrow(new HttpServerErrorException(HttpStatus.SERVICE_UNAVAILABLE));

    assertThrows(BankServiceException.class, () -> bankClient.processPayment(request));
  }

  @Test
  void processPaymentThrowsBankServiceExceptionWhenBankReturnsClientError() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877");

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenThrow(new HttpClientErrorException(HttpStatus.BAD_REQUEST));

    assertThrows(BankServiceException.class, () -> bankClient.processPayment(request));
  }

  @Test
  void processPaymentThrowsBankServiceExceptionWhenBankCannotBeReached() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877");

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenThrow(new ResourceAccessException("Connection refused"));

    assertThrows(BankServiceException.class, () -> bankClient.processPayment(request));
  }

  @Test
  void processPaymentThrowsBankServiceExceptionWhenBankReturnsNullBody() {
    PostPaymentRequest request = createPaymentRequest("2222405343248877");

    when(restTemplate.postForEntity(
        eq(BANK_SERVICE_URL),
        org.mockito.ArgumentMatchers.any(BankPaymentRequest.class),
        eq(BankPaymentResponse.class)
    )).thenReturn(ResponseEntity.ok(null));

    assertThrows(BankServiceException.class, () -> bankClient.processPayment(request));
  }

  private PostPaymentRequest createPaymentRequest(String cardNumber) {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setCardNumber(cardNumber);
    request.setExpiryMonth(12);
    request.setExpiryYear(2030);
    request.setCurrency("gbp");
    request.setAmount(100);
    request.setCvv("123");
    return request;
  }

}