package edu.sst.campusequipmentlending.exception;

/** Raised when a contact email already belongs to another lending desk profile. Mapped to 409. */
public class DuplicateLendingDeskProfileEmailException extends RuntimeException {

    public DuplicateLendingDeskProfileEmailException(String email) {
        super("Contact email '" + email + "' is already used by another lending desk profile");
    }

    public DuplicateLendingDeskProfileEmailException(String email, Throwable cause) {
        super("Contact email '" + email + "' is already used by another lending desk profile", cause);
    }
}
