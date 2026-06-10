package comtax.gov.webapp.model;

import lombok.Data;

@Data
public class UserProjectRole {
    private String projectId;
    private String projectName;
    private String projectUrl;
    private String roleId; 
    private String roleName;
}
