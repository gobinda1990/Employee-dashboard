package comtax.gov.webapp.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ValidationContext {

	private Set<String> officeIds;

	private Set<String> moduleIds;

	private String officeType;
}
