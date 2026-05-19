package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.BankServiceException;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentRequest;
import com.checkout.payment.gateway.model.bank.BankPaymentResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

@Service
public class BankClient {

  private static final Logger LOG = LoggerFactory.getLogger(BankClient.class);

  private final RestTemplate restTemplate;
  private final String bankServiceUrl;

  public BankClient(RestTemplate restTemplate,
      @Value("${bank.service.url}") String bankServiceUrl) {
    this.restTemplate = restTemplate;
    this.bankServiceUrl = bankServiceUrl;
  }

  /**
   * Sends a validated payment request to the acquiring bank simulator.
   *
   * <p>The gateway validates requests before this method is called, so any failure at this point is
   * treated as a bank integration error rather than a rejected payment request.
   *
   * @param paymentRequest the validated gateway payment request
   * @return AUTHORIZED when the bank authorizes the payment, otherwise DECLINED
   * @throws BankServiceException if the bank simulator is unavailable or returns an error response
   */
  public PaymentStatus processPayment(PostPaymentRequest paymentRequest) {
    try {
      BankPaymentRequest bankRequest = createBankRequest(paymentRequest);

      LOG.debug("Sending payment request to bank service: {}", bankServiceUrl);
      ResponseEntity<BankPaymentResponse> response = restTemplate.postForEntity(
          bankServiceUrl,
          bankRequest,
          BankPaymentResponse.class
      );

      if (!response.getStatusCode().is2xxSuccessful()) {
        LOG.error("Bank service returned non-2xx status: {}", response.getStatusCode());
        throw new BankServiceException("Bank service returned error: " + response.getStatusCode());
      }

      BankPaymentResponse bankResponse = response.getBody();
      if (bankResponse == null) {
        LOG.error("Bank service returned null response body");
        throw new BankServiceException("Bank service returned empty response");
      }

      LOG.debug("Received response from bank service: {}", bankResponse);
      return bankResponse.isAuthorized() ? PaymentStatus.AUTHORIZED : PaymentStatus.DECLINED;

    } catch (HttpServerErrorException e) {
      LOG.error("Bank service returned server error ({}): {}", e.getStatusCode(), e.getMessage());
      throw new BankServiceException("Bank service unavailable: " + e.getStatusCode(), e);
    } catch (HttpClientErrorException e) {
      LOG.error("Bank service returned client error ({}): {}", e.getStatusCode(), e.getMessage());
      throw new BankServiceException("Invalid payment details submitted to bank: " + e.getStatusCode(), e);
    } catch (ResourceAccessException e) {
      LOG.error("Unable to reach bank service: {}", e.getMessage());
      throw new BankServiceException("Unable to connect to bank service: " + e.getMessage(), e);
    } catch (Exception e) {
      LOG.error("Unexpected error while calling bank service: {}", e.getMessage(), e);
      throw new BankServiceException("Unexpected error communicating with bank service: " + e.getMessage(), e);
    }
  }

  /**
   * Converts the gateway request shape into the JSON contract expected by the bank simulator.
   */
  private BankPaymentRequest createBankRequest(PostPaymentRequest paymentRequest) {
    return new BankPaymentRequest(
        paymentRequest.getCardNumber(),
        paymentRequest.getExpiryDate(),
        paymentRequest.getCurrency(),
        paymentRequest.getAmount(),
        paymentRequest.getCvv()
    );
  }
}

