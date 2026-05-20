package com.checkout.payment.gateway.controller;

import static com.checkout.payment.gateway.enums.PaymentStatus.AUTHORIZED;
import static com.checkout.payment.gateway.enums.PaymentStatus.DECLINED;
import static com.checkout.payment.gateway.enums.PaymentStatus.REJECTED;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.checkout.payment.gateway.exception.BankServiceException;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.GetPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.service.PaymentGatewayService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockBean
  private PaymentGatewayService paymentGatewayService;

  @Test
  void whenPaymentWithIdExistThenCorrectPaymentIsReturned() throws Exception {
    UUID paymentId = UUID.randomUUID();

    GetPaymentResponse payment = new GetPaymentResponse();
    payment.setId(paymentId);
    payment.setAmount(10);
    payment.setCurrency("USD");
    payment.setStatus(AUTHORIZED);
    payment.setExpiryMonth(12);
    payment.setExpiryYear(2030);
    payment.setCardNumberLastFour("4321");

    when(paymentGatewayService.getPaymentById(paymentId)).thenReturn(payment);

    mvc.perform(get("/payments/" + paymentId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.id").value(paymentId.toString()))
        .andExpect(jsonPath("$.status").value(AUTHORIZED.getName()))
        .andExpect(jsonPath("$.card_number_last_four").value("4321"))
        .andExpect(jsonPath("$.expiry_month").value(12))
        .andExpect(jsonPath("$.expiry_year").value(2030))
        .andExpect(jsonPath("$.currency").value("USD"))
        .andExpect(jsonPath("$.amount").value(10));
  }

  @Test
  void whenPaymentWithIdDoesNotExistThen404IsReturned() throws Exception {
    UUID paymentId = UUID.randomUUID();

    when(paymentGatewayService.getPaymentById(paymentId))
        .thenThrow(new EventProcessingException("Payment not found"));

    mvc.perform(get("/payments/" + paymentId))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.status").value("Error"))
        .andExpect(jsonPath("$.message").value("Payment not found"));
  }

  @Test
  void processPaymentReturnsAuthorizedPayment() throws Exception {
    UUID paymentId = UUID.randomUUID();

    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(paymentId);
    response.setStatus(AUTHORIZED);
    response.setCardNumberLastFour("8877");
    response.setExpiryMonth(12);
    response.setExpiryYear(2030);
    response.setCurrency("GBP");
    response.setAmount(100);

    when(paymentGatewayService.processPayment(any(PostPaymentRequest.class))).thenReturn(response);

    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""    
              {
                "card_number": "2222405343248877",
                "expiry_month": 12,
                "expiry_year": 2030,
                "currency": "GBP",
                "amount": 100,
                "cvv": "123"
              }
              """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(paymentId.toString()))
        .andExpect(jsonPath("$.status").value(AUTHORIZED.getName()))
        .andExpect(jsonPath("$.card_number_last_four").value("8877"))
        .andExpect(jsonPath("$.expiry_month").value(12))
        .andExpect(jsonPath("$.expiry_year").value(2030))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  void processPaymentReturnsDeclinedPayment() throws Exception {
    UUID paymentId = UUID.randomUUID();

    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(paymentId);
    response.setStatus(DECLINED);
    response.setCardNumberLastFour("8876");
    response.setExpiryMonth(12);
    response.setExpiryYear(2030);
    response.setCurrency("GBP");
    response.setAmount(100);

    when(paymentGatewayService.processPayment(any(PostPaymentRequest.class))).thenReturn(response);

    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {
              "card_number": "2222405343248876",
              "expiry_month": 12,
              "expiry_year": 2030,
              "currency": "GBP",
              "amount": 100,
              "cvv": "123"
            }
            """))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(paymentId.toString()))
        .andExpect(jsonPath("$.status").value(DECLINED.getName()))
        .andExpect(jsonPath("$.card_number_last_four").value("8876"))
        .andExpect(jsonPath("$.expiry_month").value(12))
        .andExpect(jsonPath("$.expiry_year").value(2030))
        .andExpect(jsonPath("$.currency").value("GBP"))
        .andExpect(jsonPath("$.amount").value(100));
  }

  @Test
  void processPaymentReturnsRejectedWhenCardNumberIsInvalid() throws Exception {
    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {
              "card_number": "abc123",
              "expiry_month": 12,
              "expiry_year": 2030,
              "currency": "GBP",
              "amount": 100,
              "cvv": "123"
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(REJECTED.getName()));

    verifyNoInteractions(paymentGatewayService);
  }

  @Test
  void processPaymentReturnsRejectedWhenExpiryDateIsInPast() throws Exception {
    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {
              "card_number": "2222405343248877",
              "expiry_month": 1,
              "expiry_year": 2025,
              "currency": "GBP",
              "amount": 100,
              "cvv": "123"
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(REJECTED.getName()));

    verifyNoInteractions(paymentGatewayService);
  }

  @Test
  void processPaymentReturnsAllValidationErrors() throws Exception {
    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
            {
              "card_number": "abc123",
              "expiry_month": 13,
              "expiry_year": -1,
              "currency": "AUD",
              "amount": 0,
              "cvv": "12"
            }
            """))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(REJECTED.getName()))
        .andExpect(jsonPath("$.errors", hasSize(6)))
        .andExpect(jsonPath("$.errors", containsInAnyOrder(
            "Card number must be 14-19 numeric digits",
            "Expiry month must be between 1 and 12",
            "Expiry year must be a positive number",
            "Only allowed currencies must be provided",
            "Amount must be a positive integer in minor currency units",
            "CVV must be 3-4 numeric digits"
        )));

    verifyNoInteractions(paymentGatewayService);
  }

  @Test
  void processPaymentReturnsBadGatewayWhenBankIsUnavailable() throws Exception {
    when(paymentGatewayService.processPayment(any(PostPaymentRequest.class)))
        .thenThrow(new BankServiceException("Acquiring bank is unavailable"));

    mvc.perform(post("/payments")
            .contentType(MediaType.APPLICATION_JSON)
            .content("""
              {
                "card_number": "2222405343248870",
                "expiry_month": 12,
                "expiry_year": 2030,
                "currency": "GBP",
                "amount": 100,
                "cvv": "123"
              }
              """))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.status").value("Error"))
        .andExpect(jsonPath("$.message").value("Acquiring bank is unavailable"));
  }

}
