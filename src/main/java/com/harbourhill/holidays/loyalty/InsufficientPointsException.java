package com.harbourhill.holidays.loyalty;

public class InsufficientPointsException extends RuntimeException {

    public InsufficientPointsException(String email, int requested, int available) {
        super("Member " + email + " has " + available + " points, cannot redeem " + requested);
    }
}
