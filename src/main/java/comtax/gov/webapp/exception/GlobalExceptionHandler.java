package comtax.gov.webapp.exception;

import comtax.gov.webapp.model.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.async.AsyncRequestTimeoutException;
import org.springframework.web.servlet.NoHandlerFoundException;
import java.nio.file.AccessDeniedException;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Global centralized exception handler for all controllers. Converts exceptions
 * into unified ApiResponse JSON structures.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

	// =====================================================
	// === Authentication & Authorization =================
	// =====================================================

	@ExceptionHandler({ UsernameNotFoundException.class, BadCredentialsException.class })
	public ResponseEntity<ApiResponse<?>> handleAuthErrors(Exception ex, HttpServletRequest request) {
		log.warn("Authentication error: {}", ex.getMessage());
		return build(HttpStatus.UNAUTHORIZED, "Invalid username or password.", ErrorCode.UNAUTHORIZED, request);
	}

	@ExceptionHandler({ AuthorizationDeniedException.class, AccessDeniedException.class })
	public ResponseEntity<ApiResponse<?>> handleAccessDenied(Exception ex, HttpServletRequest request) {
		log.warn("Access denied: {}", ex.getMessage());
		return build(HttpStatus.FORBIDDEN, "Access denied: You do not have permission to access this resource.",
				ErrorCode.FORBIDDEN, request);
	}

	// =====================================================
	// === Validation & Input Errors =======================
	// =====================================================

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationErrors(MethodArgumentNotValidException ex,
			HttpServletRequest request) {

		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			errors.put(error.getField(), error.getDefaultMessage());
		}

		log.warn("Validation failed: {}", errors);

		ApiResponse<Map<String, String>> response = ApiResponse.<Map<String, String>>builder()
				.status(HttpStatus.BAD_REQUEST.value()).message("Validation failed")
				.errorCode(ErrorCode.VALIDATION_ERROR).data(errors).success(false).path(request.getRequestURI())
				.requestId(UUID.randomUUID().toString()).timestamp(LocalDateTime.now()).build();

		return ResponseEntity.badRequest().body(response);
	}

	@ExceptionHandler(BindException.class)
	public ResponseEntity<ApiResponse<Map<String, String>>> handleBindErrors(BindException ex,
			HttpServletRequest request) {
		Map<String, String> errors = ex.getBindingResult().getFieldErrors().stream()
				.collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a));

		log.warn("Binding error: {}", errors);

		return ResponseEntity.badRequest()
				.body(ApiResponse.<Map<String, String>>builder().status(HttpStatus.BAD_REQUEST.value())
						.message("Binding failed").errorCode(ErrorCode.VALIDATION_ERROR).data(errors).success(false)
						.path(request.getRequestURI()).timestamp(LocalDateTime.now()).build());
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiResponse<?>> handleJsonParse(HttpMessageNotReadableException ex,
			HttpServletRequest request) {
		log.warn("Malformed JSON: {}", ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, "Malformed JSON request. Please check your request body.",
				ErrorCode.JSON_PARSE_ERROR, request);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ApiResponse<?>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request) {
		String supported = ex.getSupportedHttpMethods() != null
				? ex.getSupportedHttpMethods().stream().map(HttpMethod::name).collect(Collectors.joining(", "))
				: "N/A";

		return build(HttpStatus.METHOD_NOT_ALLOWED,
				"HTTP method '" + ex.getMethod() + "' not supported. Supported: " + supported,
				ErrorCode.MISSING_PARAMETER, request);
	}

	@ExceptionHandler(NoHandlerFoundException.class)
	public ResponseEntity<ApiResponse<?>> handleNoHandler(NoHandlerFoundException ex, HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, "The requested endpoint does not exist.", ErrorCode.RESOURCE_NOT_FOUND,
				request);
	}

	@ExceptionHandler(jakarta.validation.ConstraintViolationException.class)
	public ResponseEntity<ApiResponse<Map<String, String>>> handleConstraintViolation(
			jakarta.validation.ConstraintViolationException ex, HttpServletRequest request) {

		Map<String, String> errors = new LinkedHashMap<>();

		ex.getConstraintViolations().forEach(violation -> {
			// Extract only the simple field name, remove method path like
			// "releaseUser.req."
			String fieldPath = violation.getPropertyPath().toString();
			// remove everything before the last dot
			String simpleField = fieldPath.contains(".") ? fieldPath.substring(fieldPath.lastIndexOf('.') + 1)
					: fieldPath;

			// ✅ Use only the violation message, not the full field path
			errors.put(simpleField, violation.getMessage());
		});

		log.warn("Constraint violation: {}", errors);

		ApiResponse<Map<String, String>> response = ApiResponse.<Map<String, String>>builder()
				.status(HttpStatus.BAD_REQUEST.value()).message("Validation failed")
				.errorCode(ErrorCode.VALIDATION_ERROR).data(errors).success(false).path(request.getRequestURI())
				.requestId(UUID.randomUUID().toString()).timestamp(LocalDateTime.now()).build();

		return ResponseEntity.badRequest().body(response);
	}

	// =====================================================
	// === Domain & Business Exceptions ====================
	// =====================================================

	@ExceptionHandler(ResourceNotFoundException.class)
	public ResponseEntity<ApiResponse<?>> handleResourceNotFound(ResourceNotFoundException ex,
			HttpServletRequest request) {
		return build(HttpStatus.NOT_FOUND, ex.getMessage() != null ? ex.getMessage() : "Resource not found.",
				ErrorCode.RESOURCE_NOT_FOUND, request);
	}

	@ExceptionHandler(BusinessException.class)
	public ResponseEntity<ApiResponse<?>> handleBusinessException(BusinessException ex, HttpServletRequest request) {
		log.error("Business error [{}]: {}", ex.getErrorCode(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(),
				ErrorCode.SAVE_OPERATION_FAILED, request);
	}
	
	@ExceptionHandler(ReleaseException.class)
	public ResponseEntity<ApiResponse<?>> handleReleaseException(ReleaseException ex, HttpServletRequest request) {
		log.error("Business error [{}]: {}", ex.getErrorCode(), ex.getMessage());
		return build(HttpStatus.BAD_REQUEST, ex.getMessage(),
				ErrorCode.SAVE_OPERATION_FAILED, request);
	}
	

	@ExceptionHandler(DatabaseOperationException.class)
	public ResponseEntity<ApiResponse<?>> handleDatabaseOperation(DatabaseOperationException ex,
			HttpServletRequest request) {
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Database operation failed.", ErrorCode.DB_CONNECTION_ERROR,
				request);
	}

	@ExceptionHandler(DataSaveException.class)
	public ResponseEntity<ApiResponse<?>> handleDataSave(DataSaveException ex, HttpServletRequest request) {
		return build(HttpStatus.BAD_REQUEST, "Unable to save assignment data. Please verify and try again.",
				ErrorCode.SAVE_OPERATION_FAILED, request);
	}

	// =====================================================
	// === Infrastructure / Service Errors ================
	// =====================================================

	@ExceptionHandler({ DataAccessException.class, SQLException.class, DatabaseException.class })
	public ResponseEntity<ApiResponse<?>> handleDatabaseError(Exception ex, HttpServletRequest request) {
		log.error("Database exception: {}", ex.getMessage(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Database error occurred. Please try again later.",
				ErrorCode.DB_CONNECTION_ERROR, request);
	}

	@ExceptionHandler(ServiceException.class)
	public ResponseEntity<ApiResponse<?>> handleServiceUnavailable(ServiceException ex, HttpServletRequest request) {
		return build(HttpStatus.SERVICE_UNAVAILABLE, "Service temporarily unavailable. Please try again later.",
				ErrorCode.SERVICE_UNAVAILABLE, request);
	}

	@ExceptionHandler(EncryptionException.class)
	public ResponseEntity<ApiResponse<?>> handleEncryption(EncryptionException ex, HttpServletRequest request) {
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error occurred while securing your data.",
				ErrorCode.UNEXPECTED_ERROR, request);
	}

	@ExceptionHandler(AsyncRequestTimeoutException.class)
	public ResponseEntity<ApiResponse<?>> handleAsyncTimeout(AsyncRequestTimeoutException ex,
			HttpServletRequest request) {
		return build(HttpStatus.SERVICE_UNAVAILABLE, "Request timed out. Please try again later.",
				ErrorCode.EXTERNAL_API_TIMEOUT, request);
	}

	@ExceptionHandler(UnauthorizedReleaseException.class)
	public ResponseEntity<ApiResponse<Map<String, Object>>> handleUnauthorizedRelease(UnauthorizedReleaseException ex,
			HttpServletRequest request) {

		log.warn("Unauthorized release attempt detected: {}", ex.getMessage());

		Map<String, Object> data = new LinkedHashMap<>();
		data.put("officeId", ex.getOfficeId());
		data.put("postingId", ex.getPostingId());

		ApiResponse<Map<String, Object>> response = ApiResponse.<Map<String, Object>>builder()
				.status(HttpStatus.FORBIDDEN.value()).message(ex.getMessage()).errorCode(ErrorCode.FORBIDDEN)
				.success(false).data(data).path(request.getRequestURI()).requestId(UUID.randomUUID().toString())
				.timestamp(LocalDateTime.now()).build();

		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
	}

	// =====================================================
	// === Generic Fallback ===============================
	// =====================================================

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<?>> handleGeneric(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception: {}", ex.getMessage(), ex);
		return build(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred. Please try again later.",
				ErrorCode.UNEXPECTED_ERROR, request);
	}

	// =====================================================
	// === Utility Builder ================================
	// =====================================================

	private ResponseEntity<ApiResponse<?>> build(HttpStatus status, String message, ErrorCode code,
			HttpServletRequest request) {
		String requestId = (String) request.getAttribute("requestId");
		if (requestId == null) {
			requestId = UUID.randomUUID().toString();
		}

		ApiResponse<?> response = ApiResponse.builder().status(status.value()).message(message).errorCode(code)
				.success(status.is2xxSuccessful()).path(request.getRequestURI()).requestId(requestId)
				.timestamp(LocalDateTime.now()).build();

		return ResponseEntity.status(status).body(response);
	}
}