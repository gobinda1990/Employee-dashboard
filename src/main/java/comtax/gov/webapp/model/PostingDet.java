package comtax.gov.webapp.model;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PostingDet {
	
	private String postingId;

	@NotBlank(message = "postingType is required")
	private String postingType;
	@NotBlank(message = "officeType is required")
	private String officeType;

//	@NotEmptyList(message = "At least one office must be provided")
	@Valid
	private List<OfficeInfo> offices;

//	@NotEmptyList(message = "At least one module must be provided")
	@Valid
	private List<ModuleRow> modules;

	private String status;
	private String activeDt;
	private String inActiveDt;
	private String approverHrmsCode;
	private String approverName;
	private String remarks;
	private String releaseType;

}
