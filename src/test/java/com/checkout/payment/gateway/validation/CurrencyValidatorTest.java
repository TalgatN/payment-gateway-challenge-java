package com.checkout.payment.gateway.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.ConstraintValidatorContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mockito;

class CurrencyValidatorTest {

  private CurrencyValidator currencyValidator;
  private ConstraintValidatorContext context;

  @BeforeEach
  void setUp() {
    currencyValidator = new CurrencyValidator();
    context = Mockito.mock(ConstraintValidatorContext.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"USD", "GBP", "EUR"})
  void acceptsSupportedCurrenciesTest(String currency) {
    assertTrue(currencyValidator.isValid(currency, context));
  }

  @ParameterizedTest
  @ValueSource(strings = {"usd", "gbp", "eur", "Usd", "gBp", "EuR"})
  void acceptsSupportedCurrenciesIgnoringCaseTest(String currency) {
    assertTrue(currencyValidator.isValid(currency, context));
  }

  @ParameterizedTest
  @ValueSource(strings = {"JPY", "INR", "AUD", "CAD", "CHF", "CNY", "SEK", "NZD", "ABC", "XYZ", "123", "US$", "USDA", "U"})
  void rejectsUnsupportedCurrenciesTest(String currency) {
    assertFalse(currencyValidator.isValid(currency, context));
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {" ", "   ", "\t"})
  void allowsNullOrBlankValuesTest(String currency) {
    assertTrue(currencyValidator.isValid(currency, context));
  }

}