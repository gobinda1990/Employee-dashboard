package comtax.gov.webapp.service;

import java.util.ArrayList;
import java.util.List;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import comtax.gov.webapp.exception.ReleaseException;
import comtax.gov.webapp.model.ApiResponse;
import comtax.gov.webapp.model.PendingWorkDto;
import comtax.gov.webapp.model.PendingWorkRequest;
import comtax.gov.webapp.model.ValidationContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PendingWorkClient {

	private final RestTemplate restTemplate;

	private final ModuleUrlProvider moduleUrlProvider;

	public List<PendingWorkDto> fetchPendingWorks(String hrmsCode, ValidationContext context, String accesstoken) {

		log.info("Enter into fetchPendingWorks:--");

		List<PendingWorkDto> pendingWorks = new ArrayList<>();

		for (String moduleId : context.getModuleIds()) {
//			String url = moduleUrlProvider.getUrl(moduleId);
			String url = moduleUrlProvider.getUrl("FIN");
			if (url == null) {
				log.error("No URL configured for module {}", moduleId);
				throw new ReleaseException("ERR_PENDING_WORK_API", "No endpoint configured for module : " + moduleId);
			}
			PendingWorkRequest request = buildRequest(hrmsCode, context, moduleId);
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_JSON);
			headers.setBearerAuth(accesstoken);			
			HttpEntity<PendingWorkRequest> entity = new HttpEntity<>(request, headers);
			try {
				ResponseEntity<ApiResponse> response = restTemplate.exchange(url, HttpMethod.POST, entity, ApiResponse.class);
				log.info("response:" + response.getStatusCode());
				if (response.getStatusCode() == HttpStatus.OK) {
				    Object data = response.getBody().getData();
				    log.info("Data: {}", data);
				}

//				if (response.getBody() != null) {
//					pendingWorks.addAll(response.getBody());
//				}

			} catch (Exception ex) {
				log.error("Failed to fetch pending work for module {}:{}", moduleId, ex.getMessage());
				throw new ReleaseException("ERR_PENDING_WORK_API", "Unable to validate pending work.");
			}
		}
		return pendingWorks;
	}

	private PendingWorkRequest buildRequest(String hrmsCode, ValidationContext context, String moduleId) {

		PendingWorkRequest request = new PendingWorkRequest();
		request.setHrmsCode(hrmsCode);
		request.setModuleId(moduleId);
		request.setOfficeIds(context.getOfficeIds());
		request.setOfficeType(context.getOfficeType());
		return request;
	}
}
