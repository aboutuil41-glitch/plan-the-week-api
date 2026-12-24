package com.plantheweek.shared;

/** Becomes a 404 response. The message is shown to the client. */
public class NotFoundException extends RuntimeException {

	public NotFoundException(String message) {
		super(message);
	}
}
