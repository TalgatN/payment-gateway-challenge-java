package com.checkout.payment.gateway.validation;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.checkout.payment.gateway.model.PostPaymentRequest;
import jakarta.validation.ConstraintValidatorContext;
import java.time.YearMonth;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;

class ExpiryDateValidatorTest {

  private ExpiryDateValidator expiryDateValidator;
  private ConstraintValidatorContext context;

  @BeforeEach
  void setUp() {
    expiryDateValidator = new ExpiryDateValidator();
    context = Mockito.mock(ConstraintValidatorContext.class);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("futureExpiryDates")
  void acceptsFutureExpiryDatesTest(String scenario, Integer month, Integer year) {
    assertTrue(expiryDateValidator.isValid(requestWithExpiry(month, year), context));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("currentOrPastExpiryDates")
  void rejectsCurrentOrPastExpiryDates(String scenario, Integer month, Integer year) {
    assertFalse(expiryDateValidator.isValid(requestWithExpiry(month, year), context));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("fieldLevelValidationCases")
  void allowsFieldLevelValidationToHandleMissingOrInvalidValuesTest(String scenario, Integer month, Integer year) {
    assertTrue(expiryDateValidator.isValid(requestWithExpiry(month, year), context));
  }

  @Test
  void returnsTrueWhenRequestIsNull() {
    assertTrue(expiryDateValidator.isValid(null, context));
  }

  private static Stream<Arguments> futureExpiryDates() {
    YearMonth now = YearMonth.now();

    return Stream.of(
        Arguments.of("next month is valid", now.plusMonths(1).getMonthValue(), now.plusMonths(1).getYear()),
        Arguments.of("next year is valid", now.plusYears(1).getMonthValue(), now.plusYears(1).getYear())
    );
  }

  private static Stream<Arguments> currentOrPastExpiryDates() {
    YearMonth now = YearMonth.now();

    return Stream.of(
        Arguments.of("current month is invalid", now.getMonthValue(), now.getYear()),
        Arguments.of("previous month is invalid", now.minusMonths(1).getMonthValue(), now.minusMonths(1).getYear())
    );
  }

  private static Stream<Arguments> fieldLevelValidationCases() {
    YearMonth future = YearMonth.now().plusMonths(1);

    return Stream.of(
        Arguments.of("null month is handled by @NotNull", null, future.getYear()),
        Arguments.of("null year is handled by @NotNull", future.getMonthValue(), null),
        Arguments.of("month below range is handled by @Min", 0, future.getYear()),
        Arguments.of("month above range is handled by @Max", 13, future.getYear()),
        Arguments.of("zero year is handled by @Positive", future.getMonthValue(), 0)
    );
  }

  private static PostPaymentRequest requestWithExpiry(Integer month, Integer year) {
    PostPaymentRequest request = new PostPaymentRequest();
    request.setExpiryMonth(month);
    request.setExpiryYear(year);
    return request;
  }
}