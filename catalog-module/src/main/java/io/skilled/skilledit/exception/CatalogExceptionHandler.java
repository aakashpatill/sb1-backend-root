package io.skilled.skilledit.exception;

import io.skilled.skilledit.dto.response.FieldErrorDto;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.time.Instant;
import java.util.List;

// Runs before Boot's ProblemDetailsExceptionHandler (@Order(0)), so @Valid errors keep the "errors" list
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice(basePackages = "io.skilled.skilledit.controller")
public class CatalogExceptionHandler {

    // 1. Handles Resource not found (404)
    @ExceptionHandler(ResourceNotFoundException.class)
    public ProblemDetail handleCategoryNotFound(ResourceNotFoundException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Resource Not Found");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //2. Handles unique Constraint / Business Conflict (409)
    @ExceptionHandler(ResourceConflictException.class)
    public ProblemDetail handleDuplicateCategoryName(ResourceConflictException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setInstance(URI.create((request.getRequestURI())));
        problem.setTitle("Resource Conflict edited");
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

    //4. Video larger than the allowed maximum (413)
    @ExceptionHandler(VideoTooLargeException.class)
    public ProblemDetail handleVideoTooLarge(VideoTooLargeException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.PAYLOAD_TOO_LARGE, ex.getMessage());
        problem.setTitle("Video Too Large");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("maxSizeBytes", ex.getMaxSizeBytes());
        return problem;
    }

    //5. Video content type not allowed or mismatched (415)
    @ExceptionHandler(UnsupportedVideoTypeException.class)
    public ProblemDetail handleUnsupportedVideoType(UnsupportedVideoTypeException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage());
        problem.setTitle("Unsupported Media Type");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //6. Bad input that passed DTO validation, or video not uploaded yet (400)
    @ExceptionHandler({VideoNotUploadedException.class, IllegalArgumentException.class})
    public ProblemDetail handleBadRequest(RuntimeException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Bad Request");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //7. Caller does not own the resource (403)
    @ExceptionHandler(CourseAccessDeniedException.class)
    public ProblemDetail handleCourseAccessDenied(CourseAccessDeniedException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        problem.setTitle("Forbidden");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    //8. Course content does not meet the publish rules (409)
    @ExceptionHandler(CoursePublishValidationException.class)
    public ProblemDetail handleCoursePublishValidation(CoursePublishValidationException ex, HttpServletRequest request){
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Course Not Ready To Publish");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("timestamp", Instant.now());
        problem.setProperty("violations", ex.getViolations());
        return problem;
    }

    //9. Fallback for unhandled exceptions in catalog module (500)
//    @ExceptionHandler(Exception.class)
//    public ProblemDetail handleGenericException(Exception ex, HttpServletRequest request){
//        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred");
//        problem.setTitle("Internal Server Error");
//        problem.setInstance(URI.create(request.getRequestURI()));
//        problem.setProperty("timestamp", Instant.now());
//        return problem;
//    }
}
