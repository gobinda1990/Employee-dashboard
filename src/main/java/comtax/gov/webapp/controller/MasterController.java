package comtax.gov.webapp.controller;

import java.util.Collections;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import comtax.gov.webapp.exception.ErrorCode;
import comtax.gov.webapp.exception.ServiceException;
import comtax.gov.webapp.model.AddModuleRequest;
import comtax.gov.webapp.model.ApiResponse;
import comtax.gov.webapp.model.ResetPasswordRequest;
import comtax.gov.webapp.model.RoleDet;
import comtax.gov.webapp.model.common.ChargeDet;
import comtax.gov.webapp.model.common.CircleDet;
import comtax.gov.webapp.model.common.OfficeDet;
import comtax.gov.webapp.service.CommonUserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/dashboard/users")
@Slf4j
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
@Validated
public class MasterController {

	private final CommonUserService commonUserService;

	private final PasswordEncoder passwordEncoder;

	@GetMapping("/charge-details")
	public ResponseEntity<ApiResponse<List<ChargeDet>>> getAllCharges(HttpServletRequest request) {
		// log.info("Enter into getAllCharges :--");
		return buildListResponse(commonUserService.fetchAllCharges(), "Charge details fetched successfully",
				"No charge details found", request);
	}

	@GetMapping("/circle-details")
	public ResponseEntity<ApiResponse<List<CircleDet>>> getAllCircles(HttpServletRequest request) {
		// log.info("Enter into getAllCircles:--");
		return buildListResponse(commonUserService.fetchAllCircles(), "Circle details fetched successfully",
				"No circle details found", request);
	}

	@GetMapping("/office-details")
	public ResponseEntity<ApiResponse<List<OfficeDet>>> getAllOffices(HttpServletRequest request) {
		// log.info("Enter into getAllOffices:--");
		return buildListResponse(commonUserService.fetchAllOffices(), "Office details fetched successfully",
				"No office details found", request);
	}

	@GetMapping("/roles")
	public ResponseEntity<ApiResponse<List<RoleDet>>> getAllRoles(HttpServletRequest request) {
		// log.info("Enter into getAllRoles:--");
		return buildListResponse(commonUserService.fetchAllRoles(), "Roles fetched successfully", "No roles found",
				request);
	}

	@PostMapping("/add-module")
	public ResponseEntity<ApiResponse<String>> add_module(@Valid @RequestBody AddModuleRequest req,
			@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
		log.info("Received assignment request: {} by user {}", req, jwt.getSubject());
		try {
			commonUserService.addModule(req);
			return buildSuccessResponse("Project Add Successfully", jwt.getSubject(), request);
		} catch (ServiceException se) {
			log.error("Service error during add Module {}: {}", se.getMessage(), se);
			throw se;
		} catch (Exception ex) {
			log.error("Unexpected error during add module {}: {}", ex.getMessage(), ex);
			throw new ServiceException("Unexpected error during add Module ", ex);

		}
	}

	@PostMapping("/update-module")
	public ResponseEntity<ApiResponse<String>> update_module(@Valid @RequestBody AddModuleRequest req,
			@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
		log.info("Received assignment request: {} by user {}", req, jwt.getSubject());
		try {
			commonUserService.updateModule(req);
			return buildSuccessResponse("Project edited Successfully", jwt.getSubject(), request);
		} catch (ServiceException se) {
			log.error("Service error during Edit Module {}: {}", se.getMessage(), se);
			throw se;

		} catch (Exception ex) {
			log.error("Unexpected error during Edit module {}: {}", ex.getMessage(), ex);
			throw new ServiceException("Unexpected error during Edit Module ", ex);

		}
	}

	@PostMapping("/reset-password")
	public ResponseEntity<ApiResponse<String>> updatePassword(@Valid @RequestBody ResetPasswordRequest req,
			@AuthenticationPrincipal Jwt jwt, HttpServletRequest request) {
		log.info("Update password request: {} by user {}", req, jwt.getSubject());
		try {
			String hrms = jwt.getSubject();
			if (!req.getCaptchaInput().equalsIgnoreCase(req.getCaptcha())) {
				return ResponseEntity.status(HttpStatus.BAD_REQUEST)
						.body(ApiResponse.<String>builder().status(HttpStatus.BAD_REQUEST.value())
								.message("Invalid CAPTCHA").errorCode(ErrorCode.VALIDATION_ERROR).success(false)
								.path(request.getRequestURI()).data(null).build());
			}
			String passwd = commonUserService.passwordFromDb(hrms);
			if (!passwordEncoder.matches(req.getOldPassword(), passwd)) {
				throw new RuntimeException("Old password is incorrect");
			}
			commonUserService.updatePass(hrms, req);
			return buildSuccessResponse("Password update successfully.", jwt.getSubject(), request);
		} catch (ServiceException se) {
			log.error("Service error during Edit Module {}: {}", se.getMessage(), se);
			throw se;

		} catch (Exception ex) {
			log.error("Unexpected error during Edit module {}: {}", ex.getMessage(), ex);
			throw new ServiceException("Unexpected error during Edit Module ", ex);

		}
	}

	private <T> ResponseEntity<ApiResponse<List<T>>> buildListResponse(List<T> list, String successMsg, String emptyMsg,
			HttpServletRequest request) {
		if (list == null || list.isEmpty()) {
			log.warn(emptyMsg);
			return ResponseEntity.status(HttpStatus.NO_CONTENT)
					.body(ApiResponse.<List<T>>builder().status(HttpStatus.NO_CONTENT.value()).message(emptyMsg)
							.data(Collections.emptyList()).success(true).path(request.getRequestURI()).build());
		}
		return ResponseEntity.ok(ApiResponse.<List<T>>builder().status(HttpStatus.OK.value()).message(successMsg)
				.data(list).success(true).path(request.getRequestURI()).build());
	}

	private ResponseEntity<ApiResponse<String>> buildSuccessResponse(String msg, String hrmsCode,
			HttpServletRequest request) {
		return ResponseEntity.ok(ApiResponse.<String>builder().status(HttpStatus.OK.value()).message(msg).data(hrmsCode)
				.success(true).path(request.getRequestURI()).build());
	}

}
