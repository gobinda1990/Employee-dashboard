package comtax.gov.webapp.model;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAssignRequest {

	@NotBlank(message = "hrmsCode is required")
    private String hrmsCode; 
	@Valid
    @NotEmpty(message = "At least one posting is required")
    private List<PostingDet> postings;  
    
    private String createdBy;

}
