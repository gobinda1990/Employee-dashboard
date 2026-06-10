package comtax.gov.webapp.repo;

import static comtax.gov.webapp.constant.CommonQueryConstants.*;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import comtax.gov.webapp.exception.DataSaveException;
import comtax.gov.webapp.exception.DatabaseOperationException;
import comtax.gov.webapp.model.AddModuleRequest;
import comtax.gov.webapp.model.EmployeeCountSummary;
import comtax.gov.webapp.model.ModuleRow;
import comtax.gov.webapp.model.ResetPasswordRequest;
import comtax.gov.webapp.model.RoleDet;
import comtax.gov.webapp.model.SignupBean;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.UserProjectRole;
import comtax.gov.webapp.model.common.ChargeDet;
import comtax.gov.webapp.model.common.CircleDet;
import comtax.gov.webapp.model.common.DesignDet;
import comtax.gov.webapp.model.common.OfficeDet;
import comtax.gov.webapp.model.common.UserDet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Repository
@RequiredArgsConstructor
@Slf4j
public class CommonUserRepoImpl implements CommonUserRepo {

	private final JdbcTemplate jdbcTemplate;
	private final NamedParameterJdbcTemplate namedParameterJdbcTemplate;
	private final UserAssignRepo userAssignRepo;
	private final ObjectMapper objectMapper;

	private static final String ACTIVE_STATUS = "A";

	@Value("${file.base-url}")
	private String fileBaseUrl;

//	private static final String INACTIVE_STATUS="I";

	@Override
	@Transactional(readOnly = true)
	public List<UserProjectRole> fetchActiveProjectsAndRoles(String hrmsCode) {
		try {
			// Step 1: Fetch user assignment
			UserAssignDet userDet = userAssignRepo.fetchAssignedUser(hrmsCode);
			if (userDet == null || userDet.getPosting() == null)
				return List.of();
			// Step 2: Flatten all active modules with status = "L"
			List<ModuleRow> activeModules = userDet.getPosting().stream().flatMap(p -> p.getModules().stream())
					.filter(m -> ACTIVE_STATUS.equals(m.getStatus())).collect(Collectors.toList());

			if (activeModules.isEmpty())
				return List.of();
			// Step 3: Prepare project IDs to fetch from master table
			List<String> projectIds = activeModules.stream().map(ModuleRow::getProjectId).distinct()
					.collect(Collectors.toList());

			Map<String, Object> params = Map.of("projectIds", projectIds);

			List<UserProjectRole> projectDetails = namedParameterJdbcTemplate.query(FETCH_USER_ASSIGNED_PROJECT, params,
					(rs, rowNum) -> {
						UserProjectRole upr = new UserProjectRole();
						upr.setProjectId(rs.getString("pro_id"));
						upr.setProjectName(rs.getString("pro_name"));
						upr.setProjectUrl(rs.getString("pro_url"));
						return upr;
					});

			// Step 5: Merge role info from modules
			projectDetails.forEach(p -> activeModules.stream().filter(m -> m.getProjectId().equals(p.getProjectId()))
					.findFirst().ifPresent(m -> {
						p.setRoleId(m.getRoleId());
						p.setRoleName(m.getRoleName());
					}));

			return projectDetails;

		} catch (Exception e) {
			log.error("Error fetching projects and roles for HRMS {}: {}", hrmsCode, e.getMessage(), e);
			return List.of();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserProjectRole> fetchActiveProjectsAll() {

		List<UserProjectRole> projects = jdbcTemplate.query(FETCH_PROJECT_SQL_USER, (rs, rowNum) -> {
			UserProjectRole upr = new UserProjectRole();
			upr.setProjectId(rs.getString("pro_id"));
			upr.setProjectName(rs.getString("pro_name"));
			upr.setProjectUrl(rs.getString("pro_url"));
			return upr;
		});
		return projects;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDet getProfileDetails(String hrms_code) {

		return jdbcTemplate.queryForObject(SELECT_USER_DET, (rs, rowNum) -> {

			UserDet user = new UserDet();

			user.setHrmsCode(rs.getString("hrmsCode"));
			user.setFullName(rs.getString("fullName"));
			user.setEmail(rs.getString("email"));
			user.setPhoneNo(rs.getString("phoneNo"));
			user.setGpfNo(rs.getString("gpfNo"));
			user.setPanNo(rs.getString("panNo"));
			user.setBoId(rs.getString("boId"));
			user.setGender(rs.getString("gender"));
			user.setJoiningOrderNo(rs.getString("joiningOrderNo"));
			user.setBloodGroup(rs.getString("bloodGroup"));
			user.setHouseNo(rs.getString("houseNo"));
			user.setPoliceStation(rs.getString("policeStation"));
			user.setDistrict(rs.getString("district"));
			user.setState(rs.getString("state"));
			user.setPinCode(rs.getString("pinCode"));
			user.setDesigName(rs.getString("desigName"));
			String img = rs.getString("profileImageUrl");
			user.setProfileImageUrl(img != null ? fileBaseUrl + img : null);
			return user;
		}, ACTIVE_STATUS, hrms_code);
	}

	@Override
	@Transactional(readOnly = true)
	public List<JsonNode> fetchAssignedOffices(String hrmsCode) {

		log.info("Enter into fetchAssignedOffices for HRMS Code: {}", hrmsCode);
		try {
			return jdbcTemplate.query(SQL_FETCH_USER_OFFICES, ps -> {
				ps.setString(1, ACTIVE_STATUS);
				ps.setString(2, hrmsCode);
				ps.setString(3, ACTIVE_STATUS);
				ps.setString(4, ACTIVE_STATUS);
			}, (rs, rowNum) -> {
				String json = rs.getString("user_offices");
				if (json == null || json.isBlank()) {
					log.warn("Empty JSON returned for HRMS Code: {}", hrmsCode);
					return null;
				}
				try {
					return objectMapper.readTree(json);
				} catch (JsonProcessingException e) {
					throw new RuntimeException("Failed to parse JSON for HRMS code " + hrmsCode, e);
				}
			}).stream().filter(Objects::nonNull).toList();

		} catch (DataAccessException dae) {
			log.error("Database error while fetching assigned offices for HRMS Code: {}", hrmsCode, dae);
			throw new DatabaseOperationException("Error fetching assigned offices for HRMS code: " + hrmsCode, dae);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public List<String> fetchChargesByCircles(List<String> circleCds) {
		if (circleCds == null || circleCds.isEmpty()) {
			return List.of();
		}
		String placeholders = String.join(",", Collections.nCopies(circleCds.size(), "?"));
		String sql = String.format(SQL_CHARGE_BY_CIRCLE_TEMPLATE, placeholders);
		log.info("Executing fetchChargesByCircles with circles: {}", circleCds);
		return jdbcTemplate.query(sql, ps -> {
			for (int i = 0; i < circleCds.size(); i++) {
				ps.setString(i + 1, circleCds.get(i));
			}
		}, (rs, rowNum) -> rs.getString("charge_cd"));
	}

	@Override
	@Transactional(readOnly = true)
	public List<CircleDet> fetchAllCircles() {
		return jdbcTemplate.query(FETCH_CIRCLE_SQL, new BeanPropertyRowMapper<>(CircleDet.class));
	}

	@Override
	@Transactional(readOnly = true)
	public List<ChargeDet> fetchAllCharges() {
		return jdbcTemplate.query(FETCH_CHARGE_SQL, new BeanPropertyRowMapper<>(ChargeDet.class));
	}

	@Override
	@Transactional(readOnly = true)
	public List<DesignDet> fetchAllDesignations() {
		return jdbcTemplate.query(FETCH_DESIGNATION_SQL, new BeanPropertyRowMapper<>(DesignDet.class));
	}

	@Override
	@Transactional(readOnly = true)
	public List<OfficeDet> fetchAllOffices() {
		return jdbcTemplate.query(FETCH_OFFICE_SQL, new BeanPropertyRowMapper<>(OfficeDet.class));
	}

	@Override
	@Transactional(readOnly = true)
	public List<RoleDet> fetchAllRoles() {
		return jdbcTemplate.query(FETCH_ROLE_SQL, new BeanPropertyRowMapper<>(RoleDet.class));
	}

	@Override
	public void updateUserProfile(String hrmsCode, UserDet userDet) {
		log.info("Enter into updateUserProfile for HRMS:--{}", hrmsCode);
		jdbcTemplate.update(UPDATE_PROFILE_SQL, userDet.getJoiningOrderNo(), userDet.getBloodGroup(),
				userDet.getEmail(), userDet.getPhoneNo(), userDet.getGpfNo(), userDet.getBoId(), userDet.getHouseNo(),
				userDet.getPoliceStation(), userDet.getDistrict(), userDet.getState(), userDet.getPinCode(), hrmsCode);

	}

	@Override
	public void uploadProfileImg(String hrmsCode, String imgUrl) {
		log.info("Enter into uploadProfileImg for HRMS:--{}", hrmsCode);
		jdbcTemplate.update(UPSERT_PROFILE_IMG_URL_SQL, hrmsCode, imgUrl, ACTIVE_STATUS);

	}

	@Override
	public boolean addModule(AddModuleRequest addModuleRequest) {
		log.info("Saving main allotment data for HRMS: {}");
		try {
			int rows = jdbcTemplate.update(INSERT_PROJECT, addModuleRequest.getProjectName(),
					addModuleRequest.getProjectUrl());

			if (rows > 0) {
				log.debug("Add module successfully");
				return true;
			} else {
				log.warn("Add module failed");
				return false;
			}

		} catch (DataAccessException dae) {
			log.error("Database error saving add module", dae);
			throw new DatabaseOperationException("Error saving add module ", dae);
		} catch (Exception e) {
			log.error("Unexpected error saving add module}", e);
			throw new DataSaveException("Unexpected error saving add module ", e);
		}
	}

	@Override
	public boolean updateModule(AddModuleRequest addModuleRequest) {
		log.info("Enter into updateModule:---");
		try {
			int rows = jdbcTemplate.update(UPDATE_PROJECT, addModuleRequest.getProjectName(),
					addModuleRequest.getProjectUrl(), addModuleRequest.getProjectId());

			if (rows > 0) {
				log.debug("Edited module successfully");
				return true;
			} else {
				log.warn("Edited module failed");
				return false;
			}

		} catch (DataAccessException dae) {
			log.error("Database error saving Edited module data ", dae);
			throw new DatabaseOperationException("Error saving Edited module data  ", dae);
		} catch (Exception e) {
			log.error("Unexpected error saving Edited module  ", e);
			throw new DataSaveException("Unexpected error saving Edited module", e);
		}
	}

	@Override
	@Transactional(readOnly = true)
	public EmployeeCountSummary getCountForReport() {
		EmployeeCountSummary summary = jdbcTemplate.queryForObject(REPORT_COUNT_SQL, (rs, rowNum) -> {
			EmployeeCountSummary s = new EmployeeCountSummary();
			s.setAssignedCount(rs.getInt("assigned_count"));
			s.setCommonPoolCount(rs.getInt("common_pool_count"));
			return s;
		});
		return summary;
	}

	@Override
	@Transactional(readOnly = true)
	public Set<String> fetchValidOfficeIds() {
		Set<String> officeIds = new HashSet<>();
		officeIds.addAll(jdbcTemplate.queryForList(FETCH_CIRCLE, String.class));
		officeIds.addAll(jdbcTemplate.queryForList(FETCH_CHARGE, String.class));
		officeIds.addAll(jdbcTemplate.queryForList(FETCH_OFFICE, String.class));

		return officeIds;
	}

	@Override
	@Transactional(readOnly = true)
	public Set<String> fetchValidProjectIds() {
		List<String> ids = jdbcTemplate.queryForList(FETCH_ACTIVE_PROJECTS, String.class);
		return new HashSet<>(ids);
	}

	@Override
	public String passwordFromDb(String hrmSCode) {
		try {
			return jdbcTemplate.queryForObject(FETCH_PASSWORD, String.class, hrmSCode);
		} catch (Exception e) {
			log.info("Exception into passwordFromDb:--",e);
			return null;
		}
	}

	@Override
	public boolean updatePass(String hrmsCode, ResetPasswordRequest repassReq) {
		int rowsAffected = jdbcTemplate.update(UPDATE_PASSWORD, repassReq.getNewPassword(), hrmsCode);

		return rowsAffected > 0;
	}

	@Override
	public SignupBean getSecurityQs(String hrmsCode) {
		try {
			return jdbcTemplate.queryForObject(FETCH_SECURITY_QS,

					(rs, rowNum) -> {
						SignupBean signBn = new SignupBean();
						signBn.setHrms_code(rs.getString("hrms_code"));
						signBn.setHint_qs_cd(rs.getString("hint_qs_cd"));
						signBn.setHint_ans(rs.getString("hint_ans"));
						return signBn;
					},
					hrmsCode);
		} catch (EmptyResultDataAccessException e) {
			return null;
		}
	}

}
