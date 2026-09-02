package io.skilled.skilledit.exception;

public class DuplicateCategoryNameException extends ResourceConflictException {
    public DuplicateCategoryNameException(String name){
        super("Category already exists with name: " + name + "'");
    }
}
