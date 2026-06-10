package comtax.gov.webapp.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import comtax.gov.webapp.model.TransferOrder;
import comtax.gov.webapp.model.TransferRequest;
import comtax.gov.webapp.repo.TransferOrderRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TransferService {

	private final TransferOrderRepository transferRepo;

	public TransferOrder generateTransfer(TransferRequest request) {

//		EmployeePosting currentPosting = postingRepo.findByHrmsCodeAndStatus(request.getEmployeeHrmsCode(), "A")
//				.orElseThrow(() -> new RuntimeException("Active posting not found"));
//
//		currentPosting.setStatus("I");
//
//		currentPosting.setInActiveDt(request.getRelievingDate());
//
//		currentPosting.setReleaseType("TRANSFER");
//
//		postingRepo.save(currentPosting);
//
//		EmployeePosting newPosting = EmployeePosting.builder().postingId("POST-" + UUID.randomUUID())
//				.hrmsCode(request.getEmployeeHrmsCode()).officeId(request.getToOfficeId())
//				.officeName(request.getToOfficeName()).status("A").activeDt(request.getJoiningDate()).build();
//
//		postingRepo.save(newPosting);

		TransferOrder transferOrder = TransferOrder.builder().transferOrderId("TO-" + UUID.randomUUID())
				.employeeHrmsCode(request.getEmployeeHrmsCode()).employeeName(request.getEmployeeName())
				.fromOfficeId(request.getFromOfficeId()).fromOfficeName(request.getFromOfficeName())
				.toOfficeId(request.getToOfficeId()).toOfficeName(request.getToOfficeName())
				.transferDate(LocalDate.now()).relievingDate(request.getRelievingDate())
				.joiningDate(request.getJoiningDate()).status("TRANSFERRED").remarks(request.getRemarks()).build();

		return transferRepo.save(transferOrder);
	}

	public List<TransferOrder> getAllTransfers() {

//		return transferRepo.findAll();
		List<TransferOrder> transferOrders = List.of(

			    TransferOrder.builder()
			            .transferOrderId("TO-1001")
			            .employeeHrmsCode("2026000001")
			            .employeeName("Amit Kumar")
			            .fromOfficeId("011")
			            .fromOfficeName("H.Q.")
			            .toOfficeId("021")
			            .toOfficeName("Regional Office")
			            .transferDate(LocalDate.of(2026, 5, 15))
			            .relievingDate(LocalDate.of(2026, 5, 20))
			            .joiningDate(LocalDate.of(2026, 5, 25))
			            .status("TRANSFERRED")
			            .remarks("Administrative transfer")
			            .build(),

			    TransferOrder.builder()
			            .transferOrderId("TO-1002")
			            .employeeHrmsCode("2026000002")
			            .employeeName("Rahul Sharma")
			            .fromOfficeId("021")
			            .fromOfficeName("Regional Office")
			            .toOfficeId("031")
			            .toOfficeName("Circle Office")
			            .transferDate(LocalDate.of(2026, 5, 18))
			            .relievingDate(LocalDate.of(2026, 5, 22))
			            .joiningDate(LocalDate.of(2026, 5, 28))
			            .status("PENDING")
			            .remarks("Transfer due to promotion")
			            .build(),

			    TransferOrder.builder()
			            .transferOrderId("TO-1003")
			            .employeeHrmsCode("2026000003")
			            .employeeName("Priya Das")
			            .fromOfficeId("031")
			            .fromOfficeName("Circle Office")
			            .toOfficeId("041")
			            .toOfficeName("Division Office")
			            .transferDate(LocalDate.of(2026, 5, 10))
			            .relievingDate(LocalDate.of(2026, 5, 14))
			            .joiningDate(LocalDate.of(2026, 5, 19))
			            .status("COMPLETED")
			            .remarks("Mutual transfer")
			            .build(),

			    TransferOrder.builder()
			            .transferOrderId("TO-1004")
			            .employeeHrmsCode("2026000004")
			            .employeeName("Sneha Patnaik")
			            .fromOfficeId("041")
			            .fromOfficeName("Division Office")
			            .toOfficeId("011")
			            .toOfficeName("H.Q.")
			            .transferDate(LocalDate.of(2026, 5, 12))
			            .relievingDate(LocalDate.of(2026, 5, 16))
			            .joiningDate(LocalDate.of(2026, 5, 21))
			            .status("TRANSFERRED")
			            .remarks("Office restructuring")
			            .build(),

			    TransferOrder.builder()
			            .transferOrderId("TO-1005")
			            .employeeHrmsCode("2026000005")
			            .employeeName("Gobinda Samal")
			            .fromOfficeId("051")
			            .fromOfficeName("District Office")
			            .toOfficeId("021")
			            .toOfficeName("Regional Office")
			            .transferDate(LocalDate.of(2026, 5, 14))
			            .relievingDate(LocalDate.of(2026, 5, 18))
			            .joiningDate(LocalDate.of(2026, 5, 24))
			            .status("APPROVED")
			            .remarks("General transfer")
			            .build()

			);
		return transferOrders;
		
	}

//	public List<EmployeePosting> getPostingHistory(String hrmsCode) {
//
//		return postingRepo.findByHrmsCodeOrderByActiveDtDesc(hrmsCode);
//	}
}
