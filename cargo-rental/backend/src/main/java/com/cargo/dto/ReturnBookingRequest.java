package com.cargo.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Body of a car return: { "kmDriven": 1029, "returnTime": "09:00" }.
 * Kept as JsonNode so non-integer km or a malformed time can be rejected with 400.
 */
public class ReturnBookingRequest {
  private JsonNode kmDriven;
  private JsonNode returnTime;

  public JsonNode getKmDriven() { return kmDriven; }
  public void setKmDriven(JsonNode kmDriven) { this.kmDriven = kmDriven; }

  public JsonNode getReturnTime() { return returnTime; }
  public void setReturnTime(JsonNode returnTime) { this.returnTime = returnTime; }
}
