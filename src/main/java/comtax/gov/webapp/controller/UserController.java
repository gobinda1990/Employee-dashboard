package comtax.gov.webapp.controller;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import comtax.gov.webapp.exception.ErrorCode;
import comtax.gov.webapp.exception.ServiceException;
import comtax.gov.webapp.model.*;
import comtax.gov.webapp.model.common.*;
import comtax.gov.webapp.service.CommonUserService;
import comtax.gov.webapp.service.SaveOrReleaseService;
import comtax.gov.webapp.service.UserAssignService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Controller responsible for managing user assignments, releases, and
 * dashboard-related user operations.
 */
@RestController
@RequestMapping("/dashboard/users")
@Slf4j
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Validated
public class UserController {

	private final UserAssignService userAssignService;     
	private final CommonUserService commonUserService;
	private final SaveOrReleaseService saveOrReleaseService;	

	@PostMapping("/assign")
	public ResponseEntity<ApiResponse<?>> assignRolesAndProjects(@Valid @RequestBody UserAssignRequest req,
			BindingResult bindingResult, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {

		String hrms = jwt.getSubject();
		String name=jwt.getClaim("fullName");		
	    log.info("Enter into assignRolesAndProjects method:",hrms);
	    String clientIp = getClientIp(request);
		if (bindingResult.hasErrors()) {
			var errors = bindingResult.getFieldErrors().stream()
					.collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> b));

			return ResponseEntity.badRequest()
					.body(ApiResponse.<Object>builder().status(HttpStatus.BAD_REQUEST.value())
							.message("Validation failed").errorCode(ErrorCode.VALIDATION_ERROR).data(errors)
							.success(false).path(request.getRequestURI()).timestamp(LocalDateTime.now()).build());
		}
		saveOrReleaseService.saveAssignData(req, hrms,name,clientIp);
		return ResponseEntity.ok(ApiResponse.<String>builder().status(HttpStatus.OK.value())
				.message("Roles and projects assigned successfully").success(true).data(req.getHrmsCode())
				.path(request.getRequestURI()).timestamp(LocalDateTime.now()).build());
	}

	// === Release Assigned Users =================================
	@PostMapping("/release-assignment")
	public ResponseEntity<ApiResponse<String>> releaseUser(@Valid @RequestBody ReleaseAssignmentRequest req,
			BindingResult bindingResult, @AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {

		String hrms = jwt.getSubject();
		String name=jwt.getClaim("fullName");	
	    String accesToken=jwt.getTokenValue();
	    String clientIp = getClientIp(request);
		log.info(" Enter into releaseUser method:--{}",hrms);

		// ─── Handle validation errors ─────────────────────────────
		if (bindingResult.hasErrors()) {
			Map<String, String> errors = bindingResult.getFieldErrors().stream()
					.collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> b));

			ApiResponse<String> response = ApiResponse.<String>builder().status(HttpStatus.BAD_REQUEST.value())
					.message("Validation failed").errorCode(ErrorCode.VALIDATION_ERROR).success(false)
					.data(errors.toString()).path(request.getRequestURI()).timestamp(LocalDateTime.now()).build();

			return ResponseEntity.badRequest().body(response);
		}
		// ─── Execute release operation ─────────────────────────────
		boolean released = saveOrReleaseService.releaseAssignData(req, hrms,name,clientIp,accesToken);

		HttpStatus status = released ? HttpStatus.OK : HttpStatus.INTERNAL_SERVER_ERROR;
		String message = released ? "Employee release processed successfully." : "Failed to process employee release.";

		ApiResponse<String> response = ApiResponse.<String>builder().status(status.value()).message(message)
				.success(released).data(req.getHrmsCode()).path(request.getRequestURI()).timestamp(LocalDateTime.now())
				.build();

		log.info("[Release] Completed for HRMS={} by Approver={}", req.getHrmsCode(), hrms);
		return ResponseEntity.status(status).body(response);
	}

	// ============================================================
	// === Current User Details ===================================
	// ============================================================

	@GetMapping("/current-user")
	public ResponseEntity<ApiResponse<UserDet>> getCurrentUser(@AuthenticationPrincipal Jwt jwt) {
		String hrmsCode = jwt.getSubject();
		// log.info("[CurrentUser] Fetching details for HRMS={}", hrmsCode);
		List<String> roles = extractRoles(jwt);
		UserDet user;
		if (roles.contains("Super Admin")) {
			user = new UserDet();
			user.setRole(roles);
		} else {
			user = commonUserService.getAssignedOffices(hrmsCode);
			user.setRole(roles);
		}
		return ResponseEntity.ok(ApiResponse.success("Current user fetched successfully", user));
	}

	// ============================================================
	// === Common Pool Users ======================================
	// ============================================================

	@GetMapping("/commonpool")
	public ResponseEntity<ApiResponse<List<UserDet>>> getCommonPoolUsers(@AuthenticationPrincipal Jwt jwt,
			HttpServletRequest request) {
		//String requester = jwt.getSubject();
		// log.info("[CommonPool] Requested by HRMS={}", requester);
		List<UserDet> list = userAssignService.fetchCommonPoolUsers();
		return buildListResponse(list, "User details fetched successfully", "No user details found", request);
	}

	// ============================================================
	// === Assigned Users =========================================
	// ============================================================

	@GetMapping("/assigned")
	public ResponseEntity<ApiResponse<List<UserAssignDet>>> getAssignedUsers(@AuthenticationPrincipal Jwt jwt,
			HttpServletRequest request) {

		String hrmsCode = jwt.getSubject();
		String role = extractPrimaryRole(jwt);
		// log.info("[AssignedUsers] HRMS={} | Role={}", hrmsCode, role);

		List<UserAssignDet> assigned = userAssignService.fetchAllAssignedUsers(role, hrmsCode);
		return buildListResponse(assigned, "Assigned users fetched successfully", "No assigned users found", request);
	}

	// ============================================================
	// === Additional Posting =====================================
	// ============================================================

	@GetMapping("/additional/{postingType}")
	public ResponseEntity<ApiResponse<List<UserAssignDet>>> getAdditionalPostings(@AuthenticationPrincipal Jwt jwt,
			HttpServletRequest request, @PathVariable String postingType) {

		String hrmsCode = jwt.getSubject();
		String role = extractPrimaryRole(jwt);

		try {
			List<UserAssignDet> result = userAssignService.fetchAllAssignedUsersForAdditional(hrmsCode, postingType,role);
			return buildListResponse(result, "Eligible users for additional posting", "No assigned users found",
					request);
		} catch (Exception ex) {
			log.error("[AdditionalPosting] Error for HRMS={} | {}", hrmsCode, ex.getMessage(), ex);
			throw new ServiceException("Failed to fetch assigned users", ex);
		}
	}

	// ============================================================
	// === Fetch User Details =====================================
	// ============================================================

	@GetMapping("/user-details/{hrmsCd}")
	public ResponseEntity<ApiResponse<UserAssignDet>> getUserDetails(@PathVariable String hrmsCd) {
		//log.info("[UserDetails] Fetching details for HRMS={}", hrmsCd);
		UserAssignDet user = userAssignService.getUserDet(hrmsCd);
		//log.info("{}",user);
		return ResponseEntity.ok(ApiResponse.success("Assigned user details fetched successfully", user));
	}

	@GetMapping("/user-history/{hrmsCd}")
	public ResponseEntity<ApiResponse<UserAssignDet>> getUserHistory(@PathVariable String hrmsCd) {
		//log.info("[UserHistory] Fetching history for HRMS={}", hrmsCd);
		UserAssignDet user = userAssignService.getUserHistory(hrmsCd);
		return ResponseEntity.ok(ApiResponse.success("User assignment history fetched successfully", user));
	}
	
	@GetMapping("/user-notification")
	public ResponseEntity<ApiResponse<List<String>>> userNotification(@AuthenticationPrincipal Jwt jwt) {

		String hrmsCode = jwt.getSubject();

		List<String> notifications = userAssignService.getUserNotifications(hrmsCode);

		return ResponseEntity.ok(ApiResponse.success("Notifications fetched successfully", notifications));
	}

	// ============================================================
	// === Helper Methods =========================================
	// ============================================================

	private <T> ResponseEntity<ApiResponse<List<T>>> buildListResponse(List<T> list, String successMsg, String emptyMsg,
			HttpServletRequest request) {

		if (list == null || list.isEmpty()) {
			log.warn("[ListResponse] {}", emptyMsg);
			return ResponseEntity.status(HttpStatus.NO_CONTENT)
					.body(ApiResponse.<List<T>>builder().status(HttpStatus.NO_CONTENT.value()).message(emptyMsg)
							.data(Collections.emptyList()).success(true).path(request.getRequestURI())
							.timestamp(LocalDateTime.now()).build());
		}

		return ResponseEntity.ok(ApiResponse.<List<T>>builder().status(HttpStatus.OK.value()).message(successMsg)
				.data(list).success(true).path(request.getRequestURI()).timestamp(LocalDateTime.now()).build());
	}

	private List<String> extractRoles(Jwt jwt) {
		return jwt.getClaimAsStringList("roles").stream().map(role -> role.replaceFirst("ROLE_", ""))
				.collect(Collectors.toList());
	}

	private String extractPrimaryRole(Jwt jwt) {
		List<String> roles = extractRoles(jwt);
		return roles.isEmpty() ? null : roles.get(0);
	}
	
	private String getClientIp(HttpServletRequest request) {
		String xfHeader = request.getHeader("X-Forwarded-For");
		if (xfHeader != null && !xfHeader.isBlank()) {
			return xfHeader.split(",")[0].trim();
		}
		return request.getRemoteAddr();
	}
}