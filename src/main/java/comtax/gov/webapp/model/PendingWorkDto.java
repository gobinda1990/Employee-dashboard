package comtax.gov.webapp.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PendingWorkDto {

    private String officeId;

    private String officeName;

    private String moduleId;

    private String moduleName;
}
