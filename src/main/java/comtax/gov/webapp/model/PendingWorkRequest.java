package comtax.gov.webapp.model;

import java.util.Set;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingWorkRequest {

	private String hrmsCode;

	private Set<String> officeIds;

	private String moduleId;

	private String officeType;
}
