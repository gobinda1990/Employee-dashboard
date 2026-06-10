package comtax.gov.webapp.service;

import static comtax.gov.webapp.constant.QueryConstants.*;
import comtax.gov.webapp.exception.BusinessException;
import comtax.gov.webapp.exception.ResourceNotFoundException;
import comtax.gov.webapp.model.*;
import comtax.gov.webapp.repo.CommonUserRepo;
import comtax.gov.webapp.repo.UserAssignRepo;
import comtax.gov.webapp.util.AssignUserVerified;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SaveOrReleaseService {

	private final UserAssignRepo userAssignRep;
	private final CommonUserRepo commonUserRepo;	
	private final PendingWorkValidator pendingWorkValidator;

	// SAVE / MERGE ASSIGNMENT 
	@Transactional(rollbackFor = Exception.class)
	public boolean saveAssignData(UserAssignRequest request, String approverHrmsCode, String apprName,
			String clientIp) {

		log.info("Saving assignment for HRMS {}", request.getHrmsCode());

		Set<String> validOffices = commonUserRepo.fetchValidOfficeIds();
		Set<String> validProjects = commonUserRepo.fetchValidProjectIds();

		AssignUserVerified.sanitize(request, validOffices, validProjects);

		if (CollectionUtils.isEmpty(request.getPostings()))
			throw new BusinessException("ERR_NO_POSTINGS", "At least one valid posting is required");

		UserAssignDet det = userAssignRep.fetchAssignedUser(request.getHrmsCode());

		if (det == null) {
			det = new UserAssignDet();
			det.setHrmsCode(request.getHrmsCode());
			det.setPosting(new ArrayList<>());
		}

		Map<String, PostingDet> postingIdMap = det.getPosting().stream().filter(p -> p.getPostingId() != null)
				.collect(Collectors.toMap(PostingDet::getPostingId, p -> p));

		Map<String, PostingDet> postingKeyMap = det.getPosting().stream()
				.collect(Collectors.toMap(this::buildPostingKey, p -> p, (a, b) -> a));

		for (PostingDet reqPosting : request.getPostings()) {

			validateOfficeConflicts(det, reqPosting);

			/* UPDATE BY POSTING ID */
			if (reqPosting.getPostingId() != null) {

				PostingDet existing = postingIdMap.get(reqPosting.getPostingId());

				if (existing != null) {
					mergePosting(existing, reqPosting, approverHrmsCode, apprName);
					continue;
				}
			}

			/* MERGE BY KEY */
			String key = buildPostingKey(reqPosting);

			PostingDet existing = postingKeyMap.get(key);

			if (existing != null) {
				mergePosting(existing, reqPosting, approverHrmsCode, apprName);
				continue;
			}

			/* CREATE NEW POSTING */
			if (reqPosting.getPostingId() == null)
				reqPosting.setPostingId(generatePostingId());

			initPosting(reqPosting, approverHrmsCode, apprName);

			det.getPosting().add(reqPosting);

			postingKeyMap.put(key, reqPosting);
		}

		removeDuplicateModules(det);

		det.setStatus(ACTIVE_STATUS);

		userAssignRep.saveUserAssignments(det, approverHrmsCode, clientIp);
//		String postingTypeA = request.getPostings().stream().filter(p -> "A".equalsIgnoreCase(p.getPostingType()))
//				.map(PostingDet::getPostingType).findFirst().orElse(null);
		
		Optional<String> postingTypeA = request.getPostings().stream()
		        .map(PostingDet::getPostingType)
		        .filter("A"::equalsIgnoreCase)
		        .findFirst();
		log.info("posting:--"+postingTypeA);
		if (postingTypeA.isPresent()) {

			String apprHrmsCodeM = det.getPosting().stream()
					.filter(posting -> "M".equalsIgnoreCase(posting.getPostingType()))
					.map(PostingDet::getApproverHrmsCode).findFirst().orElse(null);
           log.info(""+apprHrmsCodeM);
           
           String msg = "Additional posting assigned: User "
        	        + request.getHrmsCode()
        	        + " was assigned by Admin "
        	        + approverHrmsCode + ".";
           
			userAssignRep.saveUserNotification(apprHrmsCodeM, approverHrmsCode, request.getHrmsCode(), msg);

		}

		String roleIdForProject1 = request.getPostings().stream().filter(p -> !CollectionUtils.isEmpty(p.getModules()))
				.flatMap(p -> p.getModules().stream()).filter(m -> "1".equals(m.getProjectId()))
				.map(ModuleRow::getRoleId).findFirst().orElse(null);
		
		if (roleIdForProject1 != null)
			userAssignRep.saveRoleForAssign(request.getHrmsCode(), roleIdForProject1, approverHrmsCode, clientIp);

		userAssignRep.updateUserStatus(request.getHrmsCode(), ACTIVE_STATUS, approverHrmsCode, clientIp);
		log.info("Assignment merge complete for HRMS {}, inactive records preserved.", request.getHrmsCode());
		return true;
	}

	// INIT POSTING
	private void initPosting(PostingDet posting, String approver, String apprName) {

		posting.setStatus(ACTIVE_STATUS);
		posting.setActiveDt(today());
		posting.setApproverHrmsCode(approver);
		posting.setApproverName(apprName);
		if (!CollectionUtils.isEmpty(posting.getOffices())) {

			for (OfficeInfo office : posting.getOffices()) {

				office.setStatus(ACTIVE_STATUS);
				office.setActiveDt(today());
				office.setApproverHrmsCode(approver);
				office.setApproverName(apprName);
			}
		}

		if (!CollectionUtils.isEmpty(posting.getModules())) {

			List<String> officeIds = posting.getOffices().stream().map(OfficeInfo::getOfficeId)
					.collect(Collectors.toList());

			for (ModuleRow module : posting.getModules()) {

				module.setStatus(ACTIVE_STATUS);
				module.setActiveDt(today());
				module.setApproverHrmsCode(approver);
				module.setApproverName(apprName);

				if (CollectionUtils.isEmpty(module.getOfficeIds()))
					module.setOfficeIds(new ArrayList<>(officeIds));
			}
		}
	}

	// MERGE POSTING
	private void mergePosting(PostingDet existing, PostingDet incoming, String approver, String apprName) {

		mergeOffices(existing, incoming, approver, apprName);

		mergeModules(existing, incoming, approver, apprName);

		syncModuleOffices(existing);
	}

	// MERGE OFFICES
	private void mergeOffices(PostingDet existing, PostingDet incoming, String approver, String apprName) {

		if (CollectionUtils.isEmpty(incoming.getOffices()))
			return;

		if (existing.getOffices() == null)
			existing.setOffices(new ArrayList<>());

		Set<String> officeIds = existing.getOffices().stream().map(OfficeInfo::getOfficeId).collect(Collectors.toSet());

		for (OfficeInfo office : incoming.getOffices()) {

			if (!officeIds.contains(office.getOfficeId())) {

				office.setStatus(ACTIVE_STATUS);
				office.setActiveDt(today());
				office.setApproverHrmsCode(approver);
				office.setApproverName(apprName);
				existing.getOffices().add(office);
			}
		}
	}

	private void mergeModules(PostingDet existing, PostingDet incoming, String approver, String apprName) {

		if (CollectionUtils.isEmpty(incoming.getModules()))
			return;

		if (existing.getModules() == null)
			existing.setModules(new ArrayList<>());

		Map<String, ModuleRow> moduleMap = existing.getModules().stream()
				.collect(Collectors.toMap(ModuleRow::getProjectId, m -> m));

		List<String> officeIds = existing.getOffices().stream().map(OfficeInfo::getOfficeId)
				.collect(Collectors.toList());

		for (ModuleRow newModule : incoming.getModules()) {

			ModuleRow existingModule = moduleMap.get(newModule.getProjectId());

			if (existingModule == null) {

				newModule.setStatus(ACTIVE_STATUS);
				newModule.setActiveDt(today());
				newModule.setApproverHrmsCode(approver);
				newModule.setApproverName(apprName);
				if (CollectionUtils.isEmpty(newModule.getOfficeIds()))
					newModule.setOfficeIds(new ArrayList<>(officeIds));

				existing.getModules().add(newModule);

				continue;
			}

			if (existingModule.getOfficeIds() == null)
				existingModule.setOfficeIds(new ArrayList<>());

			List<String> incomingOfficeIds = newModule.getOfficeIds();

			if (CollectionUtils.isEmpty(incomingOfficeIds))
				incomingOfficeIds = officeIds;

			for (String officeId : incomingOfficeIds) {

				if (!existingModule.getOfficeIds().contains(officeId))
					existingModule.getOfficeIds().add(officeId);
			}
		}
	}

	private void syncModuleOffices(PostingDet posting) {

		List<String> officeIds = posting.getOffices().stream().map(OfficeInfo::getOfficeId)
				.collect(Collectors.toList());

		for (ModuleRow module : posting.getModules()) {

			if (module.getOfficeIds() == null)
				module.setOfficeIds(new ArrayList<>());

			for (String officeId : officeIds) {

				if (!module.getOfficeIds().contains(officeId))
					module.getOfficeIds().add(officeId);
			}
		}
	}

	private void removeDuplicateModules(UserAssignDet det) {

		for (PostingDet posting : det.getPosting()) {

			if (CollectionUtils.isEmpty(posting.getModules()))
				continue;

			Map<String, ModuleRow> unique = new LinkedHashMap<>();

			for (ModuleRow m : posting.getModules()) {

				unique.putIfAbsent(m.getProjectId(), m);
			}

			posting.setModules(new ArrayList<>(unique.values()));
		}
	}

	private void validateOfficeConflicts(UserAssignDet det, PostingDet reqPosting) {

		if (CollectionUtils.isEmpty(reqPosting.getOffices()))
			return;

		Set<String> reqOffices = reqPosting.getOffices().stream().map(OfficeInfo::getOfficeId)
				.collect(Collectors.toSet());

		for (PostingDet existing : det.getPosting()) {

			if (CollectionUtils.isEmpty(existing.getOffices()))
				continue;

			for (OfficeInfo office : existing.getOffices()) {

				if (reqOffices.contains(office.getOfficeId())
						&& !Objects.equals(existing.getPostingType(), reqPosting.getPostingType())) {

					throw new BusinessException("ERR_OFFICE_CONFLICT",
							"Office Name " + office.getOfficeName() + " already used for Main posting.");
				}
			}
		}
	}

	private String buildPostingKey(PostingDet posting) {

		List<String> officeIds = Optional.ofNullable(posting.getOffices()).orElse(Collections.emptyList()).stream()
				.map(OfficeInfo::getOfficeId).sorted().collect(Collectors.toList());

		return posting.getPostingType() + "-" + posting.getOfficeType() + "-" + String.join(",", officeIds);
	}

	private String generatePostingId() {

		return "POST-" + UUID.randomUUID();
	}

	private String today() {

		return LocalDate.now().format(DateTimeFormatter.ofPattern(DATE_FORMAT_DDMMYYYY));
	}

	@Transactional(rollbackFor = Exception.class)
	public boolean releaseAssignData(ReleaseAssignmentRequest request, String adminHrms, String apprName,
			String clientIp,String accessToken) {
        
		log.info("Release details:--"+request.getPostings());
		UserAssignDet det = userAssignRep.fetchUserHistory(request.getHrmsCode());

		if (det == null)
			throw new ResourceNotFoundException("Assignment not found");

		String inactiveDate = today();
		for (PostingDet reqPosting : request.getPostings()) {

			PostingDet posting = det.getPosting().stream()
					.filter(p -> Objects.equals(p.getPostingId(), reqPosting.getPostingId())).findFirst().orElse(null);

			if (posting == null)
				continue;
            log.info("Db:--"+posting);
			Set<String> offices = extractOfficeIds(reqPosting);
			Set<String> modules = extractProjectIds(reqPosting);	
//			String officeType =  reqPosting.getOfficeType();
			
			pendingWorkValidator.validatePendingWork(det,posting,offices,modules,reqPosting.getOfficeType(),request.getHrmsCode(),accessToken);
			

			releaseModules(posting, modules, inactiveDate, adminHrms, apprName);
			releaseOffices(posting, offices, inactiveDate, adminHrms, apprName);

			autoDeactivateModules(posting, inactiveDate, adminHrms, apprName);
			updatePostingStatus(posting, inactiveDate, adminHrms, apprName);
		}

		updateUserStatus(det, request.getHrmsCode(), adminHrms, clientIp);

		return true;
	}

	private void releaseModules(PostingDet posting, Set<String> modules, String inactiveDate, String adminHrms,
			String apprNam) {

		if (CollectionUtils.isEmpty(modules))
			return;

		for (ModuleRow module : posting.getModules()) {

			if (modules.contains(module.getProjectId())) {

				module.setStatus(INACTIVE_STATUS);
				module.setInActiveDt(inactiveDate);
				module.setApproverHrmsCode(adminHrms);
				module.setApproverName(apprNam);
				module.setOfficeIds(new ArrayList<>());
			}
		}
	}

	private void releaseOffices(PostingDet posting, Set<String> offices, String inactiveDate, String adminHrms,
			String apprNam) {

		if (CollectionUtils.isEmpty(offices))
			return;

		for (OfficeInfo office : posting.getOffices()) {

			if (offices.contains(office.getOfficeId())) {

				office.setStatus(INACTIVE_STATUS);
				office.setInActiveDt(inactiveDate);
				office.setInActiveDt(inactiveDate);
				office.setApproverHrmsCode(adminHrms);
			}
		}

		for (ModuleRow module : posting.getModules()) {

			if (module.getOfficeIds() != null)
				module.getOfficeIds().removeIf(offices::contains);
		}
	}

	private void autoDeactivateModules(PostingDet posting, String inactiveDate, String adminHrms, String apprNam) {

		for (ModuleRow module : posting.getModules()) {

			if (CollectionUtils.isEmpty(module.getOfficeIds())) {

				module.setStatus(INACTIVE_STATUS);
				module.setInActiveDt(inactiveDate);
				module.setApproverHrmsCode(adminHrms);
				module.setApproverName(apprNam);
			}
		}
	}

	private void updatePostingStatus(PostingDet posting, String inactiveDate, String adminHrms, String apprNam) {

		boolean allInactive = posting.getOffices().stream().noneMatch(o -> ACTIVE_STATUS.equals(o.getStatus()));

		if (allInactive) {

			posting.setStatus(INACTIVE_STATUS);
			posting.setInActiveDt(inactiveDate);
			posting.setApproverHrmsCode(adminHrms);
			posting.setApproverName(apprNam);
			posting.getModules().forEach(m -> {

				m.setStatus(INACTIVE_STATUS);
				m.setInActiveDt(inactiveDate);
				m.setApproverHrmsCode(adminHrms);
				m.setApproverName(apprNam);
				m.setOfficeIds(new ArrayList<>());
			});
		}
	}

	private void updateUserStatus(UserAssignDet det, String hrmsCode, String admin, String clientIp) {

		boolean anyActive = det.getPosting().stream().anyMatch(p -> ACTIVE_STATUS.equals(p.getStatus()));

		if (anyActive) {
			det.setStatus(ACTIVE_STATUS);
			userAssignRep.updateUserAssignments(det, admin, clientIp);
		} else {
			det.setStatus(INACTIVE_STATUS);
			userAssignRep.updateUserAssignments(det, admin, clientIp);
			userAssignRep.releaseUserAssignments(det, admin, clientIp);
			userAssignRep.updateUserStatus(hrmsCode, INACTIVE_STATUS, admin, clientIp);
		}
	}

	private Set<String> extractOfficeIds(PostingDet posting) {

		return Optional.ofNullable(posting.getOffices()).orElse(Collections.emptyList()).stream()
				.map(OfficeInfo::getOfficeId).collect(Collectors.toSet());
	}

	private Set<String> extractProjectIds(PostingDet posting) {

		return Optional.ofNullable(posting.getModules()).orElse(Collections.emptyList()).stream()
				.map(ModuleRow::getProjectId).collect(Collectors.toSet());
	}	
	
	//Release office and modules valdation check
	
	/*
     * =========================================
     * VALIDATION
     * =========================================
     */

	/*
	 * =========================================
	 * VALIDATE PENDING WORK
	 * =========================================
	 */

//	private void validatePendingWork(UserAssignDet det, PostingDet posting, Set<String> selectedOfficeIds,
//			Set<String> selectedModuleIds, String officeType, String hrmsCode) {
//
//		log.info("Enter into validatePendingWork:--");
//		ValidationContext context = buildValidationContext(posting, selectedOfficeIds, selectedModuleIds, officeType);
//
//		log.info("Validation Offices : {}", context.getOfficeIds());
//
//		log.info("Validation Modules : {}", context.getModuleIds());
//		
//		List<PendingWorkDto> pendingWorks = buildPendingWorkDtos(posting, context.getOfficeIds(),context.getModuleIds());
//
//		/*
//		 * PRODUCTION REPOSITORY CALL
//		 */
//
////	    List<PendingWorkDto> pendingWorks =
////	            pendingWorkRepository.findPendingWorks(
////	                    hrmsCode,
////	                    context.getOfficeIds(),
////	                    context.getModuleIds(),
////	                    context.getOfficeType()
////	            );
//
//		if (!pendingWorks.isEmpty()) {
//
//			throw new ReleaseException("ERR_PENDING_WORK", buildValidationMessage(pendingWorks));
//		}
//	}
	
//	private void validatePendingWork(UserAssignDet det, PostingDet posting, Set<String> selectedOfficeIds,
//			Set<String> selectedModuleIds, String officeType, String hrmsCode) {
//
//		log.info("Enter into validatePendingWork");
//
//		ValidationContext context = buildValidationContext(posting, selectedOfficeIds, selectedModuleIds, officeType);
//
//		List<PendingWorkDto> pendingWorks = new ArrayList<>();
//
//		for (String moduleId : context.getModuleIds()) {
//
//			String url = getPendingWorkUrl(moduleId);
//
//			if (url == null) {
//				log.warn("No URL configured for module : {}", moduleId);
//				continue;
//			}
//
//			PendingWorkRequest request = new PendingWorkRequest();
//			request.setHrmsCode(hrmsCode);
//			request.setOfficeIds(context.getOfficeIds());
//			request.setModuleId(moduleId);
//			request.setOfficeType(context.getOfficeType());
//
//			ResponseEntity<List<PendingWorkDto>> response = restTemplate.exchange(url, HttpMethod.POST,
//					new HttpEntity<>(request), new ParameterizedTypeReference<List<PendingWorkDto>>() {
//					});
//
//			if (response.getBody() != null) {
//				pendingWorks.addAll(response.getBody());
//			}
//		}
//
//		if (!pendingWorks.isEmpty()) {
//			throw new ReleaseException("ERR_PENDING_WORK", buildValidationMessage(pendingWorks));
//		}
//	}
//
//	// BUILD VALIDATION CONTEXT	
//	private ValidationContext buildValidationContext(PostingDet posting, Set<String> selectedOfficeIds,
//			Set<String> selectedModuleIds, String officeType) {
//
//		Set<String> officeIds = new HashSet<>();
//
//		Set<String> moduleIds = new HashSet<>();
//
//		List<ModuleRow> modules = posting.getModules();
//
//		// CASE 1: OFFICE SELECTED -> validate all modules under office 
//		if (!selectedOfficeIds.isEmpty()) {
//
//			officeIds.addAll(selectedOfficeIds);
//
//			modules.stream()
//					.filter(module -> module.getOfficeIds() != null
//							&& module.getOfficeIds().stream().anyMatch(selectedOfficeIds::contains))
//					.map(ModuleRow::getProjectId).forEach(moduleIds::add);
//		}
//
//		// CASE 2: MODULE SELECTED -> validate all/offices under module 
//		if (!selectedModuleIds.isEmpty()) {
//
//			moduleIds.addAll(selectedModuleIds);
//
//			modules.stream().filter(module -> selectedModuleIds.contains(module.getProjectId()))
//					.map(ModuleRow::getOfficeIds).filter(Objects::nonNull).flatMap(List::stream)
//					.forEach(officeIds::add);
//		}
//
//		return ValidationContext.builder().officeIds(officeIds).moduleIds(moduleIds).officeType(officeType).build();
//	}
//	
//	private String getPendingWorkUrl(String moduleId) {
//
//	    Map<String, String> moduleUrlMap = Map.of(
//	            "FIN", "http://finance-service/api/pending-work",
//	            "EST", "http://establishment-service/api/pending-work",
//	            "PAY", "http://payroll-service/api/pending-work",
//	            "LEA", "http://leave-service/api/pending-work"
//	    );
//
//	    return moduleUrlMap.get(moduleId);
//	}
//
//	// BUILD DTO WITH NAMES	 
//	private List<PendingWorkDto> buildPendingWorkDtos(PostingDet posting, Set<String> officeIds,
//			Set<String> moduleIds) {
//
//		List<PendingWorkDto> pendingWorks = new ArrayList<>();
//		// Office Name Mapping	
//		Map<String, String> officeNameMap = posting.getOffices().stream()
//				.collect(Collectors.toMap(OfficeInfo::getOfficeId, OfficeInfo::getOfficeName));
//
//		// Module Mapping		
//		posting.getModules().stream().filter(module -> moduleIds.contains(module.getProjectId())).forEach(module -> {
//
//			if (module.getOfficeIds() == null) {
//				return;
//			}
//			module.getOfficeIds().stream().filter(officeIds::contains).forEach(officeId -> {
//				pendingWorks.add(new PendingWorkDto(officeId, officeNameMap.get(officeId), module.getProjectId(),
//						module.getProjectName()));
//			});
//		});
//
//		return pendingWorks;
//	}
//
//	// ERROR MESSAGE
//	private String buildValidationMessage(List<PendingWorkDto> pendingWorks) {
//
//		// Office -> Modules
//		Map<String, Set<String>> officeModules = pendingWorks.stream().collect(Collectors.groupingBy(
//				PendingWorkDto::getOfficeName, Collectors.mapping(PendingWorkDto::getModuleName, Collectors.toSet())));
//
//		// Module -> Offices
//		Map<String, Set<String>> moduleOffices = pendingWorks.stream().collect(Collectors.groupingBy(
//				PendingWorkDto::getModuleName, Collectors.mapping(PendingWorkDto::getOfficeName, Collectors.toSet())));
//
//		List<String> messages = new ArrayList<>();
//
//		// Same Office -> Multiple Modules	
//		officeModules.forEach((office, modules) -> {
//			if (modules.size() > 1) {
//				messages.add(String.format("Office [%s] has pending work for Modules [%s]", office,
//						String.join(", ", modules)));
//			}
//		});
//
//		// Same Module -> Multiple Offices	
//		moduleOffices.forEach((module, offices) -> {
//			if (offices.size() > 1) {
//				messages.add(String.format("Module [%s] has pending work for Offices [%s]", module,
//						String.join(", ", offices)));
//			}
//		});
//
//		// Fallback Single Mapping	
//		if (messages.isEmpty()) {
//			List<String> singleMessages = pendingWorks.stream().map(work -> String
//					.format("Office [%s] has pending work for Module [%s]", work.getOfficeName(), work.getModuleName()))
//					.distinct().collect(Collectors.toList());
//			messages.addAll(singleMessages);
//		}
//		return String.join(" | ", messages);
//	}
	
}