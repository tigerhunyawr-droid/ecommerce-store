package com.taimoor.store.service;

/** A business-rule failure: the request is understood but cannot be done (HTTP 409). */
public class StoreException extends RuntimeException {
    public StoreException(String message) {
        super(message);
    }
}
