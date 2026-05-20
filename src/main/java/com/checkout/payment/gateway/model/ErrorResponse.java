package com.checkout.payment.gateway.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public class ErrorResponse {

  @JsonProperty("status")
  private final String status;

  @JsonProperty("message")
  private final String message;

  @JsonInclude(JsonInclude.Include.NON_EMPTY)
  @JsonProperty("errors")
  private final List<String> errors;

  public ErrorResponse(String status, String message) {
    this(status, message, List.of());
  }

  public ErrorResponse(String status, String message, List<String> errors) {
    this.status = status;
    this.message = message;
    this.errors = List.copyOf(errors);
  }

  public String getStatus() {
    return status;
  }

  public String getMessage() {
    return message;
  }

  public List<String> getErrors() {
    return errors;
  }

  @Override
  public String toString() {
    return "ErrorResponse{" +
        "message='" + message + '\'' +
        ", errors=" + errors +
        ", status='" + status + '\'' +
        '}';
  }
}
