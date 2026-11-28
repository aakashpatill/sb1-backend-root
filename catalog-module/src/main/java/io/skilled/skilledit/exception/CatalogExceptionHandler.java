package io.skilled.skilledit.exception;

import io.skilled.skilledit.dto.response.FieldErrorDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.List;

@RestControllerAdvice(basePackages = "io.skilled.skilledit.controller")
public class CatalogExceptionHandler {

    // 1. Handles Resource not found (404)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleCategoryNotFound(CategoryNotFoundException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Category Not Found");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //2. Handles unique Constraint / Business Conflict (409)
    @ExceptionHandler(ResourceConflictException.class)
    public ProblemDetail handleDuplicateCategoryName(DuplicateCategoryNameException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setInstance(URI.create((request.getRequestURI())));
        problem.setTitle("Category Name Conflict");
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //3. Handles DTO validation Failures via @Valid (400)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Validation failed for one or more fields");
        problem.setTitle("Invalid Request Content");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());

        List<FieldErrorDto> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(err -> new FieldErrorDto(err.getField(), err.getDefaultMessage()))
                .toList();
        problem.setProperty("errors", errors);
        return problem;
    }

    //4. Fallback for unhandled exceptions in catalog module (500)
//    @ExceptionHandler(Exception.class)
//    public ProblemDetail handleGenericException(Exception ex, HttpServletRequest request){
//        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
//        problem.setTitle("Internal Server Error");
//        problem.setInstance(URI.create(request.getRequestURI()));
//        problem.setProperty("timestamp", Instant.now());
//        return problem;
//    }
}
