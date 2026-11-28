package io.skilled.skilledit.exception;

import java.util.UUID;

public class SectionNotFoundException extends ResourceNotFoundException {
    public SectionNotFoundException(UUID sectionId) {
        super("Section not found with ID: " + sectionId);
    }
}
