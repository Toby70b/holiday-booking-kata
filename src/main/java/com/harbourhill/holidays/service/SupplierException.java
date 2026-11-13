package com.harbourhill.holidays.service;

public class SupplierException extends RuntimeException {

    private final String supplierCode;

    public SupplierException(String supplierCode, String message) {
        super(message);
        this.supplierCode = supplierCode;
    }

    public SupplierException(String supplierCode, String message, Throwable cause) {
        super(message, cause);
        this.supplierCode = supplierCode;
    }

    public String getSupplierCode() {
        return supplierCode;
    }
}
