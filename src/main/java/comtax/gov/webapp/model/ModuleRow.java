package comtax.gov.webapp.model;

import java.util.List;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ModuleRow {

	@NotBlank(message = "projectId is required")
	private String projectId;
	private String projectName;
	@NotBlank(message = "roleId is required")
	private String roleId;	
	private List<String> officeIds;	
	private String roleName;
	private String status;
	private String activeDt;
	private String inActiveDt;
	private String approverHrmsCode;
	private String approverName;

}
