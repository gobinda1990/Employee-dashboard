package comtax.gov.webapp.service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import comtax.gov.webapp.exception.ReleaseException;
import comtax.gov.webapp.model.ModuleRow;
import comtax.gov.webapp.model.PendingWorkDto;
import comtax.gov.webapp.model.PostingDet;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.ValidationContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class PendingWorkValidator {

	
	private final PendingWorkClient pendingWorkClient;

	public void validatePendingWork(UserAssignDet det, PostingDet posting, Set<String> selectedOfficeIds,
			Set<String> selectedModuleIds, String officeType, String hrmsCode,String accessToken) {

		log.info("Starting pending work validation");

		ValidationContext context = build(posting, selectedOfficeIds, selectedModuleIds, officeType);

		List<PendingWorkDto> pendingWorks = pendingWorkClient.fetchPendingWorks(hrmsCode, context,accessToken);

		if (!pendingWorks.isEmpty()) {
			throw new ReleaseException("ERR_PENDING_WORK", buildMessage(pendingWorks));
		}
	}

	public ValidationContext build(PostingDet posting, Set<String> selectedOfficeIds, Set<String> selectedModuleIds,
			String officeType) {

		Set<String> officeIds = new HashSet<>();
		Set<String> moduleIds = new HashSet<>();

		List<ModuleRow> modules = posting.getModules();

		if (!selectedOfficeIds.isEmpty()) {

			officeIds.addAll(selectedOfficeIds);

			modules.stream()
					.filter(module -> module.getOfficeIds() != null
							&& module.getOfficeIds().stream().anyMatch(selectedOfficeIds::contains))
					.map(ModuleRow::getProjectId).forEach(moduleIds::add);
		}

		if (!selectedModuleIds.isEmpty()) {

			moduleIds.addAll(selectedModuleIds);

			modules.stream().filter(module -> selectedModuleIds.contains(module.getProjectId()))
					.map(ModuleRow::getOfficeIds).filter(Objects::nonNull).flatMap(List::stream)
					.forEach(officeIds::add);
		}

		return ValidationContext.builder().officeIds(officeIds).moduleIds(moduleIds).officeType(officeType).build();
	}

	public String buildMessage(List<PendingWorkDto> pendingWorks) {

		Map<String, Set<String>> officeModules = pendingWorks.stream().collect(Collectors.groupingBy(
				PendingWorkDto::getOfficeName, Collectors.mapping(PendingWorkDto::getModuleName, Collectors.toSet())));

		Map<String, Set<String>> moduleOffices = pendingWorks.stream().collect(Collectors.groupingBy(
				PendingWorkDto::getModuleName, Collectors.mapping(PendingWorkDto::getOfficeName, Collectors.toSet())));

		List<String> messages = new ArrayList<>();

		officeModules.forEach((office, modules) -> {
			if (modules.size() > 1) {
				messages.add(String.format("Office [%s] has pending work for Modules [%s]", office,
						String.join(", ", modules)));
			}
		});

		moduleOffices.forEach((module, offices) -> {
			if (offices.size() > 1) {
				messages.add(String.format("Module [%s] has pending work for Offices [%s]", module,
						String.join(", ", offices)));
			}
		});

		if (messages.isEmpty()) {

			messages.addAll(
					pendingWorks.stream().map(work -> String.format("Office [%s] has pending work for Module [%s]",
							work.getOfficeName(), work.getModuleName())).distinct().toList());
		}

		return String.join(" | ", messages);
	}
}
