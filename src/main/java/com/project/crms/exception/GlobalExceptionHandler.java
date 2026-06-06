package com.project.crms.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;

@ControllerAdvice
public class GlobalExceptionHandler {
    
    private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

   
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Void> handleMissingStaticResources(NoResourceFoundException ex) {
        logger.debug("Static asset missing request bypassed cleanly: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }
     
    
     //Handles custom validation exceptions
     
    @ExceptionHandler(ValidationException.class)
    public Object handleValidationException(ValidationException ex, HttpServletRequest request) {
        logger.warn("Validation error: {}", ex.getMessage());
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", ex.getMessage());
            if (ex.getFieldName() != null) {
                errorResponse.put("field", ex.getFieldName());
            }
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        return createErrorPageModelAndView("400", ex.getMessage());
    }

    
     // Handles @Valid annotation validation errors
     
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleMethodArgumentNotValid(MethodArgumentNotValidException ex) {
        Map<String, Object> errorResponse = new HashMap<>();
        Map<String, String> fieldErrors = new HashMap<>();
        
        ex.getBindingResult().getFieldErrors().forEach(error ->
            fieldErrors.put(error.getField(), error.getDefaultMessage())
        );
        
        errorResponse.put("message", "Validation failed");
        errorResponse.put("errors", fieldErrors);
        logger.warn("Method argument validation failed: {}", fieldErrors);
        return ResponseEntity.badRequest().body(errorResponse);
    }

    // Handles resource not found exceptions
     
    @ExceptionHandler(ResourceNotFoundException.class)
    public Object handleResourceNotFoundException(ResourceNotFoundException ex, HttpServletRequest request) {
        logger.warn("Resource not found: {}", ex.getMessage());
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(errorResponse);
        }
        
        return createErrorPageModelAndView("404", ex.getMessage());
    }

    
      //Handles manager not found exceptions
     
    @ExceptionHandler(ManagerNotFoundException.class)
    public Object handleManagerNotFoundException(ManagerNotFoundException ex, HttpServletRequest request) {
        logger.warn("Manager not found: {}", ex.getMessage());
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", ex.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(errorResponse);
        }
        
        return createErrorPageModelAndView("401", ex.getMessage());
    }

    // Handles invalid reassignment exceptions
     
    @ExceptionHandler(InvalidReassignmentException.class)
    public Object handleInvalidReassignmentException(InvalidReassignmentException ex, HttpServletRequest request) {
        logger.warn("Invalid reassignment: {}", ex.getMessage());
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", ex.getMessage());
            if (ex.getReason() != null) {
                errorResponse.put("reason", ex.getReason());
            }
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        return createErrorPageModelAndView("400", ex.getMessage());
    }

    
     //Handles quote approval exceptions
     
    @ExceptionHandler(QuoteApprovalException.class)
    public Object handleQuoteApprovalException(QuoteApprovalException ex, HttpServletRequest request) {
        logger.warn("Quote approval failed: {}", ex.getMessage());
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", ex.getMessage());
            if (ex.getCurrentStatus() != null) {
                errorResponse.put("currentStatus", ex.getCurrentStatus());
            }
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        return createErrorPageModelAndView("400", ex.getMessage());
    }

   // Handles general unexpected server failures
     
    @ExceptionHandler(Exception.class)
    public Object handleGeneralException(Exception ex, HttpServletRequest request) {
        logger.error("Unexpected error occurred", ex);
        
        if (isAjaxRequest(request)) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("message", "An unexpected error occurred");
            errorResponse.put("details", ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(errorResponse);
        }
        
        return createErrorPageModelAndView("500", "An unexpected error occurred on our end.");
    }



    //Inspects request headers to determine if request is from a background Javascript fetch loop
     
    private boolean isAjaxRequest(HttpServletRequest request) {
        String header = request.getHeader("X-Requested-With");
        String acceptHeader = request.getHeader("Accept");
        return "XMLHttpRequest".equalsIgnoreCase(header) || 
               (acceptHeader != null && acceptHeader.contains("application/json"));
    }

  
    private ModelAndView createErrorPageModelAndView(String statusCode, String systemMessage) {
        ModelAndView mav = new ModelAndView();
        mav.addObject("status", statusCode);
        mav.addObject("error", systemMessage);
        mav.setViewName("error"); // Routes cleanly to src/main/resources/templates/error.html
        return mav;
    }
}