package com.checkout.payment.gateway.service;

import com.checkout.payment.gateway.enums.PaymentStatus;
import com.checkout.payment.gateway.exception.EventProcessingException;
import com.checkout.payment.gateway.model.GetPaymentResponse;
import com.checkout.payment.gateway.model.PostPaymentRequest;
import com.checkout.payment.gateway.model.PostPaymentResponse;
import com.checkout.payment.gateway.repository.PaymentsRepository;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

  private static final Logger LOG = LoggerFactory.getLogger(PaymentGatewayService.class);

  private final PaymentsRepository paymentsRepository;
  private final BankClient bankClient;

  public PaymentGatewayService(PaymentsRepository paymentsRepository, BankClient bankClient) {
    this.paymentsRepository = paymentsRepository;
    this.bankClient = bankClient;
  }

  /**
   * Processes a payment request through the payment gateway.
   * The flow is:
   * 1. Call the acquiring bank to process the payment
   * 2. Store the payment result in the repository
   * 3. Return the payment response
   * @param paymentRequest the payment request containing card details
   * @return the response of the stored payment
   */
  public PostPaymentResponse processPayment(PostPaymentRequest paymentRequest) {
    UUID paymentId = UUID.randomUUID();

    LOG.info("Processing payment with ID: {}", paymentId);

    PaymentStatus paymentStatus = bankClient.processPayment(paymentRequest);

    PostPaymentResponse paymentResponse = paymentsRepository.add(
        getPostPaymentResponse(paymentId, paymentStatus, paymentRequest));

    LOG.info("Payment processed and stored. ID: {}, Status: {}", paymentId, paymentStatus);

    return paymentResponse;
  }

  /**
   * Retrieves a previously processed payment by its ID.
   *
   * @param id the payment ID
   * @return the payment response
   * @throws EventProcessingException if the payment is not found
   */

  public GetPaymentResponse getPaymentById(UUID id) {
    LOG.debug("Requesting access to payment with ID {}", id);

    PostPaymentResponse payment = paymentsRepository.get(id)
        .orElseThrow(() -> new EventProcessingException("Payment not found"));

    return getGetPaymentResponse(payment);
  }

  private PostPaymentResponse getPostPaymentResponse(UUID paymentId, PaymentStatus status, PostPaymentRequest paymentRequest) {
    PostPaymentResponse response = new PostPaymentResponse();
    response.setId(paymentId);
    response.setStatus(status);
    response.setCardNumberLastFour(paymentRequest.getCardNumberLastFour()); //Save last four digits
    response.setExpiryMonth(paymentRequest.getExpiryMonth());
    response.setExpiryYear(paymentRequest.getExpiryYear());
    response.setCurrency(paymentRequest.getCurrency()); // save normalized currency
    response.setAmount(paymentRequest.getAmount());
    return response;
  }

  private GetPaymentResponse getGetPaymentResponse(PostPaymentResponse payment) {
    GetPaymentResponse response = new GetPaymentResponse();
    response.setId(payment.getId());
    response.setStatus(payment.getStatus());
    response.setCardNumberLastFour(payment.getCardNumberLastFour());
    response.setExpiryMonth(payment.getExpiryMonth());
    response.setExpiryYear(payment.getExpiryYear());
    response.setCurrency(payment.getCurrency());
    response.setAmount(payment.getAmount());
    return response;
  }

}
