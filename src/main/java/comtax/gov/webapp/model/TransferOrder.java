package comtax.gov.webapp.model;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "transfer_order")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransferOrder {

    @Id
    private String transferOrderId;

    private String employeeHrmsCode;

    private String employeeName;

    private String fromOfficeId;

    private String fromOfficeName;

    private String toOfficeId;

    private String toOfficeName;

    private LocalDate transferDate;

    private LocalDate relievingDate;

    private LocalDate joiningDate;

    private String status;

    private String remarks;
}
