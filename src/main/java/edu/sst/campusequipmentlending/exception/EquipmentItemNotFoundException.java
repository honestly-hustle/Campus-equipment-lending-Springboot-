package edu.sst.campusequipmentlending.exception;

/** Raised when a requested equipment item ID does not exist. Mapped to 404. */
public class EquipmentItemNotFoundException extends RuntimeException {

    public EquipmentItemNotFoundException(Long id) {
        super("Equipment item with id " + id + " was not found");
    }
}
