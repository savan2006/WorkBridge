package net.workBridge.WorkBridge.exception.common;

public class RequestAlreadyAcceptedException
        extends RuntimeException {

    public RequestAlreadyAcceptedException(String message) {
        super(message);
    }
}
