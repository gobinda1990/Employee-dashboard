package comtax.gov.webapp.service;

import java.util.*;
import java.util.function.Supplier;
import org.springframework.dao.DataAccessException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.fasterxml.jackson.databind.JsonNode;
import comtax.gov.webapp.exception.ServiceException;
import comtax.gov.webapp.model.*;
import comtax.gov.webapp.model.common.*;
import comtax.gov.webapp.repo.CommonUserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommonUserServiceImpl implements CommonUserService {

    private final CommonUserRepo commonUserRepo;
    
    private final PasswordEncoder passwordEncoder;

    /* -------------------- PROJECTS -------------------- */

    @Override
    public List<UserProjectRole> fetchActiveProjectsAll() {
       // log.info("Fetching all active projects...");
        try {
            List<UserProjectRole> result = commonUserRepo.fetchActiveProjectsAll();
          //  log.debug("Found {} active projects.", result.size());
            return result;
        } catch (Exception e) {
            log.error("Exception into fetchActiveProjectsAll:--", e.getMessage());
            throw new ServiceException("Unable to fetch active projects", e);
        }
    }

    @Override
    public List<UserProjectRole> getActiveProjectsAndRoles(String hrmsCode) {
        Objects.requireNonNull(hrmsCode, "HRMS code cannot be null");
       // log.info("Fetching active projects and roles for HRMS [{}]", hrmsCode);
        try {
            List<UserProjectRole> result = commonUserRepo.fetchActiveProjectsAndRoles(hrmsCode);
          //  log.debug("Found {} projects for HRMS [{}]", result.size(), hrmsCode);
            return result;
        } catch (Exception e) {
            log.error("Exception into getActiveProjectsAndRoles:--"+ e.getMessage());
            throw new ServiceException("Failed to fetch projects for HRMS: " + hrmsCode, e);
        }
    }

    /* -------------------- USER PROFILE -------------------- */

    @Override
    public UserDet getProfileDetails(String hrmsCode) {
        Objects.requireNonNull(hrmsCode, "HRMS code cannot be null");
      //  log.info("Fetching user profile for HRMS [{}]", hrmsCode);
        try {
            UserDet userProfile = commonUserRepo.getProfileDetails(hrmsCode);
            if (userProfile == null) {
                log.warn("No profile found for HRMS [{}]", hrmsCode);
                throw new ServiceException("User profile not found for HRMS: " + hrmsCode);
            }
            return userProfile;
        } catch (DataAccessException dae) {
            log.error("Exception into getProfileDetails:--", dae.getMessage());
            throw new ServiceException("Failed to fetch user profile for HRMS: " + hrmsCode, dae);
        }
    }

    /* -------------------- ASSIGNED OFFICES -------------------- */

    @Override
    public UserDet getAssignedOffices(String hrmsCode) {
        Objects.requireNonNull(hrmsCode, "HRMS code cannot be null or blank");
      //  log.info("Fetching assigned offices for HRMS [{}]", hrmsCode);

        List<JsonNode> results = commonUserRepo.fetchAssignedOffices(hrmsCode);
        if (results == null || results.isEmpty()) {
            log.warn("No assigned offices found for HRMS [{}]", hrmsCode);
            return null;
        }

        UserDet user = parseAssignedOffices(hrmsCode, results);
      //  log.debug("Parsed assigned offices successfully for HRMS [{}]", hrmsCode);
        return user;
    }

    private UserDet parseAssignedOffices(String hrmsCode, List<JsonNode> results) {
        List<String> officeTypes = new ArrayList<>();
        List<String> circleCds = new ArrayList<>();
        List<String> chargeCds = new ArrayList<>();
        List<String> officeCds = new ArrayList<>();
        String lastOfficeType = null;

        for (JsonNode node : results) {
            String officeType = node.path("officeType").asText(null);
            if (officeType == null) continue;

            officeTypes.add(officeType);
            JsonNode officesNode = node.path("offices");
            if (officesNode.isArray()) {
                for (JsonNode office : officesNode) {
                    String officeId = office.path("officeId").asText();
                    switch (officeType) {
                        case "CI" -> circleCds.add(officeId);
                        case "CH" -> chargeCds.add(officeId);
                        case "OF" -> officeCds.add(officeId);
                        default -> log.debug("Unhandled officeType [{}]", officeType);
                    }
                }
            }
            lastOfficeType = officeType;
        }

        if (!circleCds.isEmpty()) {
            List<String> chargesFromDb = commonUserRepo.fetchChargesByCircles(circleCds);
            chargeCds.addAll(chargesFromDb);
            log.debug("Fetched {} charge codes from {} circles", chargesFromDb.size(), circleCds.size());
        }

        UserDet user = new UserDet();
        user.setHrmsCode(hrmsCode);
        user.setPostingType(lastOfficeType);
        user.setOfficeTypes(officeTypes.stream().distinct().toList());
        user.setCircleCds(circleCds.stream().distinct().toList());
        user.setChargeCds(chargeCds.stream().distinct().toList());
        user.setOfficeCds(officeCds.stream().distinct().toList());
        return user;
    }

    /* -------------------- LOOKUPS -------------------- */

    @Override
    public List<CircleDet> fetchAllCircles() {
        return safeFetchList("circles", commonUserRepo::fetchAllCircles);
    }

    @Override
    public List<ChargeDet> fetchAllCharges() {
        return safeFetchList("charges", commonUserRepo::fetchAllCharges);
    }

    @Override
    public List<DesignDet> fetchAllDesignations() {
        return safeFetchList("designations", commonUserRepo::fetchAllDesignations);
    }

    @Override
    public List<RoleDet> fetchAllRoles() {
        return safeFetchList("roles", commonUserRepo::fetchAllRoles);
    }

    @Override
    public List<OfficeDet> fetchAllOffices() {
        return safeFetchList("offices", commonUserRepo::fetchAllOffices);
    }

    private <T> List<T> safeFetchList(String entityName, Supplier<List<T>> fetcher) {
        try {
            List<T> list = fetcher.get();
            log.debug("Fetched {} {}", list.size(), entityName);
            return list;
        } catch (DataAccessException dae) {
            log.error("DB error while fetching {}", entityName, dae);
            throw new ServiceException("Failed to fetch " + entityName + " list", dae);
        }
    }

    /* -------------------- PROFILE UPDATES -------------------- */

    @Override
    @Transactional
    public void updateProfile(String hrmsCode, UserDet userDet) {
        Objects.requireNonNull(hrmsCode, "HRMS code cannot be null");
        Objects.requireNonNull(userDet, "User details cannot be null");
        log.info("Updating profile for HRMS [{}]", hrmsCode);
        try {
            commonUserRepo.updateUserProfile(hrmsCode, userDet);
            log.debug("Profile updated successfully for HRMS [{}]", hrmsCode);
        } catch (DataAccessException dae) {
            log.error("DB error while updating profile for HRMS [{}]", hrmsCode, dae);
            throw new ServiceException("Failed to update profile for HRMS: " + hrmsCode, dae);
        }
    }

    @Override
    @Transactional
    public void uploadProfileImg(String hrmsCode, String imgUrl) {
        Objects.requireNonNull(hrmsCode, "HRMS code cannot be null");
        Objects.requireNonNull(imgUrl, "Image URL cannot be null");
        log.info("Uploading profile image for HRMS [{}]", hrmsCode);
        try {
            commonUserRepo.uploadProfileImg(hrmsCode, imgUrl);
            log.debug("Profile image uploaded successfully for HRMS [{}]", hrmsCode);
        } catch (DataAccessException dae) {
            log.error("DB error while uploading image for HRMS [{}]", hrmsCode, dae);
            throw new ServiceException("Failed to upload profile image for HRMS: " + hrmsCode, dae);
        }
    }

    /* -------------------- MODULE MANAGEMENT -------------------- */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addModule(AddModuleRequest request) {
        Objects.requireNonNull(request, "AddModuleRequest cannot be null");
        log.info("Adding new module...");
        try {
            boolean added = commonUserRepo.addModule(request);
            log.info("Module addition result: {}", added ? "SUCCESS" : "FAILURE");
            return added;
        } catch (Exception e) {
            log.error("Error while adding module", e);
            throw new ServiceException("Failed to add module", e);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateModule(AddModuleRequest request) {
        Objects.requireNonNull(request, "AddModuleRequest cannot be null");
        log.info("Updating module...");
        try {
            boolean updated = commonUserRepo.updateModule(request);
            log.info("Module update result: {}", updated ? "SUCCESS" : "FAILURE");
            return updated;
        } catch (Exception e) {
            log.error("Error while updating module", e);
            throw new ServiceException("Failed to update module", e);
        }
    }

    /* -------------------- REPORTS -------------------- */

    @Override
    public EmployeeCountSummary getCountForReport() {
        log.info("Fetching employee count summary report...");
        try {
            EmployeeCountSummary summary = commonUserRepo.getCountForReport();
            log.debug("Report fetched: Assigned = {}, Common = {}",
                    summary.getAssignedCount(), summary.getCommonPoolCount());
            return summary;
        } catch (DataAccessException dae) {
            log.error("DB error while fetching employee count report", dae);
            throw new ServiceException("Failed to fetch employee count report", dae);
        }
    }

	@Override
	public String passwordFromDb(String hrmsCode) {		
		return commonUserRepo.passwordFromDb(hrmsCode);
	}	

	@Override
	@Transactional(rollbackFor = Exception.class)
	public boolean updatePass(String hrmsCode, ResetPasswordRequest repassReq) {
		
		log.info("Update password for HRMS Code: {}", hrmsCode);
		try {
			String encodedPassword = passwordEncoder.encode(repassReq.getNewPassword());
			repassReq.setNewPassword(encodedPassword);
			boolean isSaved = commonUserRepo.updatePass(hrmsCode,repassReq);
			if (isSaved) {				
				log.info("Update password  successful for HRMS Code: {}", hrmsCode);				
				return true;
			} else {
				log.warn(" Update password  for HRMS Code: {}", hrmsCode);
				return false;
			}
		} catch (DataAccessException re) {
			log.error("Database error during signup for HRMS Code: {}", hrmsCode, re);
			throw new ServiceException("Database error occurred during signup.", re);

		} catch (Exception ex) {
			log.error("Unexpected error during signup for HRMS Code: {}", hrmsCode, ex);
			throw new ServiceException("Unexpected error occurred during signup.", ex);
		}
	}

	@Override
	public SignupBean getSecurityQs(String hrmsCode) {		
		return commonUserRepo.getSecurityQs(hrmsCode);
	}

	
}