package edu.sst.campusequipmentlending.exception;

/** Raised when a requested lending desk profile (or listing owner) ID does not exist. Mapped to 404. */
public class LendingDeskProfileNotFoundException extends RuntimeException {

    public LendingDeskProfileNotFoundException(Long id) {
        super("Lending desk profile with id " + id + " was not found");
    }
}
