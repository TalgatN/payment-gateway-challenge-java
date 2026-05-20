package com.checkout.payment.gateway.exception;

import static com.checkout.payment.gateway.enums.PaymentStatus.REJECTED;

import com.checkout.payment.gateway.model.ErrorResponse;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

@ControllerAdvice
public class CommonExceptionHandler {

  private static final Logger LOG = LoggerFactory.getLogger(CommonExceptionHandler.class);

  @ExceptionHandler(EventProcessingException.class)
  public ResponseEntity<ErrorResponse> handleException(EventProcessingException ex) {
    LOG.error("Exception happened", ex);
    return new ResponseEntity<>(new ErrorResponse("Error", "Payment not found"),
        HttpStatus.NOT_FOUND);
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
    LOG.warn("Validation error: {}", ex.getMessage());

    List<String> validationErrors = ex.getBindingResult()
        .getAllErrors()
        .stream()
        .map(error -> error.getDefaultMessage() == null
            ? "Validation failed"
            : error.getDefaultMessage())
        .distinct()
        .toList();

    if (validationErrors.isEmpty()) {
      validationErrors = List.of("Validation failed");
    }

    String errorMessage = String.join("; ", validationErrors);

    return new ResponseEntity<>(new ErrorResponse(REJECTED.getName(), errorMessage, validationErrors),
        HttpStatus.BAD_REQUEST);
  }

  @ExceptionHandler(BankServiceException.class)
  public ResponseEntity<ErrorResponse> handleBankServiceException(BankServiceException ex) {
    LOG.error("Bank service error: {}", ex.getMessage());

    return new ResponseEntity<>(new ErrorResponse("Error", "Acquiring bank is unavailable"),
        HttpStatus.BAD_GATEWAY);
  }

}

