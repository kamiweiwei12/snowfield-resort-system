package edu.sysu.snowfield.booking.api;

public record CancelOrderResponse(String id, String status, boolean refunded, boolean replayed) {
}
