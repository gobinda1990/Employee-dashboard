package comtax.gov.webapp.model;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReleaseAssignmentRequest {
	@NotBlank(message = "hrmsCode is required")
	private String hrmsCode;
	@Valid
	@NotNull(message = "Postings cannot be null")
	@NotEmpty(message = "At least one posting must be provided")
	private List<PostingDet> postings;

}
