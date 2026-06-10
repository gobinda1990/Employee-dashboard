package comtax.gov.webapp.model;

import lombok.Data;

import java.time.LocalDate;

@Data
public class TransferRequest {

    private String employeeHrmsCode;

    private String employeeName;

    private String fromOfficeId;

    private String fromOfficeName;

    private String toOfficeId;

    private String toOfficeName;

    private LocalDate relievingDate;

    private LocalDate joiningDate;

    private String remarks;
}
