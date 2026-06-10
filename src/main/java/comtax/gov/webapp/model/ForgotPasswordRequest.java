package comtax.gov.webapp.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class ForgotPasswordRequest {
	@NotBlank(message = "HRMS Code is required")
	@Pattern(regexp = "^[0-9]{10}$", message = "HRMS Code must be exactly 10 digits")
	private String hrmsCode;

	@NotBlank(message = "Security question is required")
	private String question;

	@NotBlank(message = "Security answer is required")
	private String answer;

	@NotBlank(message = "New password is required")
	@Size(min = 8, message = "Password must be at least 8 characters")
	@Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[!@#$%^&*(),.?\":{}|<>]).*$", message = "Password must contain uppercase, lowercase, number and special character")
	private String newPassword;

	@NotBlank(message = "Captcha is required")
	private String captchaInput;
	
	private String captcha;

}
