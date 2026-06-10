package comtax.gov.webapp.model;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserAssignDet {
	
	private String hrmsCode;
    private String fullName;
    private String email;
    private String phoneNo;	
    private String desigName;
    private String boId;
    private String gender;
    private String profileImageUrl;
    private String approverHrmsCode;
    private String approverName;
    private String status;
    private LocalDateTime logDt;
    private List<PostingDet> posting;  
}
