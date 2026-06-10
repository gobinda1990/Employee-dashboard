package comtax.gov.webapp.controller;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import comtax.gov.webapp.model.TransferOrder;
import comtax.gov.webapp.model.TransferRequest;
import comtax.gov.webapp.service.TransferPdfService;
import comtax.gov.webapp.service.TransferService;
import java.util.List;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
@CrossOrigin("*")
public class TransferController {

	private final TransferService service;
	
	private final TransferPdfService transferPdfService;

	@PostMapping("/transfer/generate")
	public TransferOrder generateTransfer(@RequestBody TransferRequest request) {

		return service.generateTransfer(request);
	}

	@GetMapping("/transfer/list")
	public List<TransferOrder> getAllTransfers() {

		return service.getAllTransfers();
	}

//	@GetMapping("/posting-history/{hrmsCode}")
//	public List<EmployeePosting> postingHistory(@PathVariable String hrmsCode) {
//
//		return service.getPostingHistory(hrmsCode);
//	}

	@GetMapping("/transfer/pdf")
	public ResponseEntity<byte[]> downloadTransferPdf() {

		TransferOrder order = TransferOrder.builder().transferOrderId("TO-1001").employeeHrmsCode("2026000001")
				.employeeName("Amit Kumar").fromOfficeName("H.Q.").toOfficeName("Regional Office")
				.transferDate(java.time.LocalDate.now()).relievingDate(java.time.LocalDate.now().plusDays(3))
				.joiningDate(java.time.LocalDate.now().plusDays(7)).status("TRANSFERRED")
				.remarks("Administrative transfer").build();

		byte[] pdf = transferPdfService.generateTransferPdf(order);

		return ResponseEntity.ok()

				.header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=transfer-order.pdf")

				.contentType(MediaType.APPLICATION_PDF)

				.body(pdf);
	}
}
