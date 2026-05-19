package com.checkout.payment.gateway.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Locale;
import java.util.Set;
import org.springframework.util.StringUtils;

public class CurrencyValidator implements ConstraintValidator<ValidCurrency, String> {

  private static final Set<String> ALLOWED_CURRENCIES = Set.of("GBP", "USD", "EUR");

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (!StringUtils.hasText(value)) {
      return true; // @NotBlank handles required, empty and whitespace values
    }

    return ALLOWED_CURRENCIES.contains(value.toUpperCase(Locale.ROOT));
  }

}

