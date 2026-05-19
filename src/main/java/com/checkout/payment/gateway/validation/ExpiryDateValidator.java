package com.checkout.payment.gateway.validation;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.time.YearMonth;

public class ExpiryDateValidator implements ConstraintValidator<ValidExpiryDate, PostPaymentRequest> {

  @Override
  public boolean isValid(PostPaymentRequest value, ConstraintValidatorContext context) {
    if (value == null) {
      return true;
    }

    Integer expiryMonth = value.getExpiryMonth();
    Integer expiryYear = value.getExpiryYear();

    if (expiryMonth == null || expiryYear == null) {
      return true; // @NotNull handles missing values
    }

    if (expiryMonth < 1 || expiryMonth > 12 || expiryYear <= 0) {
      return true; // @Min/@Max handles invalid month range and @Positive handles invalid year
    }

    YearMonth expiryYearMonth = YearMonth.of(expiryYear, expiryMonth);
    YearMonth currentYearMonth = YearMonth.now();

    return expiryYearMonth.isAfter(currentYearMonth);
  }

}


