package comtax.gov.webapp.model;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OfficeInfo {
	@NotBlank(message = "officeId is required")
	private String officeId;	
	private String officeName;
	private String status;
	private String activeDt;
	private String inActiveDt;
	private String approverHrmsCode;
	private String approverName;

}
