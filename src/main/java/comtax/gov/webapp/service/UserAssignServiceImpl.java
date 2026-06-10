package comtax.gov.webapp.service;

import static comtax.gov.webapp.constant.QueryConstants.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.JsonNode;
import comtax.gov.webapp.exception.ServiceException;
import comtax.gov.webapp.model.OfficeInfo;
import comtax.gov.webapp.model.PostingDet;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.common.UserDet;
import comtax.gov.webapp.repo.CommonUserRepo;
import comtax.gov.webapp.repo.UserAssignRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserAssignServiceImpl implements UserAssignService {

	private final UserAssignRepo userAssignRepo;

	private final CommonUserRepo commonUserRepo;

	@Override
	public List<UserDet> fetchCommonPoolUsers() {
		log.info("Enter into fetchCommonPoolUsers:--");
		try {
			List<UserDet> users = userAssignRepo.fetchCommonPoolUsers();
			log.info("Fetched {} users", users.size());
			return users;
		} catch (DataAccessException dae) {
			log.error("DB error while fetching users", dae);
			throw new ServiceException("Failed to fetch users list", dae);
		}
	}

	@Override
	public List<UserAssignDet> fetchAllAssignedUsers(String role, String hrmsCode) {
		log.info("Enter into getAllUserPostings:--");
		List<UserAssignDet> assignUserList = null;
		if (role.equals("Super Admin")) {
			assignUserList = userAssignRepo.fetchAllAssignedUsers();
		} else {
			List<JsonNode> officeNodes = commonUserRepo.fetchAssignedOffices(hrmsCode);

			List<String> officeTypes = new ArrayList<>();
			List<String> circleOfficeIds = new ArrayList<>();
			List<String> chargeOfficeIds = new ArrayList<>();
			List<String> officeIds = new ArrayList<>();

			for (JsonNode node : officeNodes) {
				String officeType = node.path("officeType").asText();
				if (officeType == null || officeType.isBlank())
					continue;

				if (!officeTypes.contains(officeType)) {
					officeTypes.add(officeType);
				}

				JsonNode officesArray = node.path("offices");
				if (officesArray.isArray()) {
					for (JsonNode office : officesArray) {
						String officeId = office.path("officeId").asText();
						if (officeId == null || officeId.isBlank())
							continue;

						switch (officeType) {
						case "CI" -> {
							circleOfficeIds.add(officeId);
							log.debug("Added circleCd: {}", officeId);

							// 🔹 Fetch Charge Office IDs under this Circle
							List<String> charges = commonUserRepo.fetchChargesByCircles(circleOfficeIds);
							if (charges != null && !charges.isEmpty()) {
								chargeOfficeIds.addAll(charges);
								log.debug("Added charge office IDs for circle {}: {}", officeId, charges);
							}
						}
						case "CH" -> {
							officeIds.add(officeId);
							log.debug("Added chargeCd: {}", officeId);
						}
						case "OF" -> {
							officeIds.add(officeId);
							log.debug("Added officeCd: {}", officeId);
						}
						default -> log.warn("Unhandled officeType '{}' for officeId: {}", officeType, officeId);
						}
					}
				}
			}
//			log.info("Circle Offices: {}", circleOfficeIds);
//			log.info("Charge Offices: {}", chargeOfficeIds);
			log.info("OfficeType:{}", officeIds);
			if (officeTypes.contains("CI")) {
				assignUserList = userAssignRepo.fetchAllAssignedUsers(hrmsCode, circleOfficeIds);
				// add Charge Admin for common login
				assignUserList.addAll(
						userAssignRepo.fetchUsersByPostingProjectAndOffice(hrmsCode, chargeOfficeIds, "CH", "R2"));
			} else {
				assignUserList = userAssignRepo.fetchAllAssignedUsers(hrmsCode, officeIds);
			}
		}
		log.info("List:{}", assignUserList.size());
		return assignUserList;
	}

	@Override
	public UserAssignDet getUserDet(String hrmsCode) {
		return userAssignRepo.fetchAssignedUser(hrmsCode);
	}

	@Override
	public UserAssignDet getUserHistory(String hrmsCode) {
		return userAssignRepo.fetchUserHistory(hrmsCode);
	}

	@Override
	public List<UserAssignDet> fetchAllAssignedUsersForAdditional(String hrmsCode, String type, String role) {
		// return userAssignRepo.fetchAllAssignedUserPostingType(hrmsCode, type);

		List<UserAssignDet> assignUserList = null;
		if (role.equalsIgnoreCase("Super Admin")) {
			assignUserList = userAssignRepo.fetchAllAssignedUserPostingType(hrmsCode, type);
		} else {
			if (type.equals("M")) {
				assignUserList = userAssignRepo.fetchAllAssignedUserPostingType(hrmsCode, type);
			} else {
				List<JsonNode> officeNodes = commonUserRepo.fetchAssignedOffices(hrmsCode);

				List<String> officeTypes = new ArrayList<>();
				List<String> circleOfficeIds = new ArrayList<>();
				List<String> chargeOfficeIds = new ArrayList<>();
				List<String> officeIds = new ArrayList<>();

				for (JsonNode node : officeNodes) {
					String officeType = node.path("officeType").asText();
					if (officeType == null || officeType.isBlank())
						continue;

					if (!officeTypes.contains(officeType)) {
						officeTypes.add(officeType);
					}

					JsonNode officesArray = node.path("offices");
					if (officesArray.isArray()) {
						for (JsonNode office : officesArray) {
							String officeId = office.path("officeId").asText();
							if (officeId == null || officeId.isBlank())
								continue;

							switch (officeType) {
							case "CI" -> {
								circleOfficeIds.add(officeId);
								log.debug("Added circleCd: {}", officeId);
								List<String> charges = commonUserRepo.fetchChargesByCircles(circleOfficeIds);
								if (charges != null && !charges.isEmpty()) {
									chargeOfficeIds.addAll(charges);
									log.debug("Added charge office IDs for circle {}: {}", officeId, charges);
								}
							}
							case "CH" -> {
								officeIds.add(officeId);
								log.debug("Added chargeCd: {}", officeId);
							}
							case "OF" -> {
								officeIds.add(officeId);
								log.debug("Added officeCd: {}", officeId);
							}
							default -> log.warn("Unhandled officeType '{}' for officeId: {}", officeType, officeId);
							}
						}
					}
				}
//			log.info("Circle Offices: {}", circleOfficeIds);
//			log.info("Charge Offices: {}", chargeOfficeIds);
				log.info("OfficeType:{}", officeTypes);
				if (officeTypes.contains("CI")) {
					assignUserList = userAssignRepo.fetchAllAssignedUsers(hrmsCode, circleOfficeIds, type);
					// add Charge Admin for common login
//				assignUserList.addAll(
//						userAssignRepo.fetchUsersByPostingProjectAndOffice(hrmsCode, chargeOfficeIds, "CH", "R2"));
				} else {
					assignUserList = userAssignRepo.fetchAllAssignedUsers(hrmsCode, officeIds, type);
				}
				assignUserList = this.filterUsers(assignUserList);
			}
		}
		log.info("List:{}", assignUserList.size());
		return assignUserList;
	}

	@Override
	public List<OfficeInfo> fetchOfficeNamesForSidebar(String hrmsCode) {
		log.info("Fetching sidebar office list for HRMS: {}", hrmsCode);

		UserAssignDet userAssignDet = userAssignRepo.fetchAssignedUser(hrmsCode);
		if (userAssignDet == null || userAssignDet.getPosting() == null) {
			log.warn("No user assignment found or postings are null for HRMS: {}", hrmsCode);
			return Collections.emptyList();
		}

		List<OfficeInfo> activeOffices = userAssignDet.getPosting().stream()
				.filter(posting -> ACTIVE_STATUS.equalsIgnoreCase(posting.getStatus()))
				.flatMap(posting -> Optional.ofNullable(posting.getOffices()).orElse(Collections.emptyList()).stream()
						.filter(office -> ACTIVE_STATUS.equalsIgnoreCase(office.getStatus())))
				.map(office -> {
					OfficeInfo copy = new OfficeInfo();
					copy.setOfficeId(office.getOfficeId());
					copy.setOfficeName(office.getOfficeName());
					copy.setStatus(office.getStatus());
					copy.setActiveDt(office.getActiveDt());
					copy.setInActiveDt(office.getInActiveDt());
					return copy;
				}).collect(Collectors.toList());

		log.info("Found {} active offices for HRMS: {}", activeOffices.size(), hrmsCode);
		return activeOffices;
	}

	private List<UserAssignDet> filterUsers(List<UserAssignDet> users) {

		if (users == null)
			return Collections.emptyList();

		return users.stream().map(user -> {
			if (user.getPosting() != null) {

				List<PostingDet> filteredPostings = user.getPosting().stream()
						.filter(p -> "A".equalsIgnoreCase(p.getPostingType())).collect(Collectors.toList());

				user.setPosting(filteredPostings);
			}
			return user;
		}).collect(Collectors.toList());
	}

	@Override
	public List<String> getUserNotifications(String hrmsCode) {		
		return userAssignRepo.getUserNotifications(hrmsCode);
	}

}
