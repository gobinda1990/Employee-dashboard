package comtax.gov.webapp.repo;

import static comtax.gov.webapp.constant.CommonQueryConstants.INSERT_OPS_LOG;
import static comtax.gov.webapp.constant.QueryConstants.*;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import comtax.gov.webapp.model.PostingDet;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.common.UserDet;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Repository
@RequiredArgsConstructor
@Slf4j
public class UserAssignRepoImpl implements UserAssignRepo {

	private final JdbcTemplate jdbcTemplate;
	private final NamedParameterJdbcTemplate namedJdbcTemplate;
	private final ObjectMapper objectMapper;

	@Value("${file.base-url}")
	private String fileBaseUrl;

	@Override
	@Transactional(readOnly = true)
	public List<UserDet> fetchCommonPoolUsers() {
		log.info("Enter into fetchAllUserDetails:--");
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("usrStatusCd", INACTIVE_STATUS);
		return namedJdbcTemplate.query(FETCH_USER_ALL, params, (rs, rowNum) -> {
			UserDet user = new UserDet();
			user.setHrmsCode(rs.getString("hrmsCode"));
			user.setFullName(rs.getString("fullName"));
			user.setEmail(rs.getString("email"));
			user.setPhoneNo(rs.getString("phoneNo"));
			user.setDesigName(rs.getString("desigName"));
			user.setGpfNo(rs.getString("gpfNo"));
			user.setPanNo(rs.getString("panNo"));
			user.setBoId(rs.getString("boId"));
			user.setGender(rs.getString("gender"));
			String img = rs.getString("profileImageUrl");
			user.setProfileImageUrl(img != null ? fileBaseUrl + img : null);
			user.setLastInactiveDate(rs.getString("lastInactiveDate"));
			// Safely handle inactiveOffices array
			java.sql.Array sqlArray = rs.getArray("inactiveOffices");
			String inactiveOfficeStr;
			if (sqlArray != null) {
				String[] arr = (String[]) sqlArray.getArray();
				if (arr != null && arr.length > 0) {
					inactiveOfficeStr = Arrays.stream(arr).filter(Objects::nonNull).map(String::trim)
							.filter(s -> !s.isEmpty()).distinct().sorted(String.CASE_INSENSITIVE_ORDER)
							.collect(Collectors.joining(", "));
				} else {
					inactiveOfficeStr = "New User";
				}
			} else {
				inactiveOfficeStr = "New User";
			}
			user.setInactiveOffices(inactiveOfficeStr);
			return user;
		});
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserAssignDet> fetchAllAssignedUsers() {
		return jdbcTemplate.query(FETCH_ALL_ASSIGNED_USER, (rs, rowNum) -> mapUserAssignDet(rs), ACTIVE_STATUS);
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserAssignDet> fetchAllAssignedUsers(String hrmsCode, List<String> officeCds) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("status", ACTIVE_STATUS)
				.addValue("excludeHrmsCode", hrmsCode).addValue("officeIds", officeCds);
		return namedJdbcTemplate.query(FETCH_ALL_OFFICE_USER, params, (rs, rowNum) -> mapUserAssignDet(rs));
	}

	@Override
	public boolean saveUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp) {
		try {
			String json = objectMapper.writeValueAsString(userDet.getPosting());
			int cnt = jdbcTemplate.update(INSERT_POSTING_ASSIGN, userDet.getHrmsCode(), json, approverHrmsCode,
					ACTIVE_STATUS);
			saveOpsLogData(clientIp,approverHrmsCode,"user_assign_det","I");
			return cnt > 0;
		} catch (Exception e) {
			log.error("Failed to save assignment for HRMS {}: {}", userDet.getHrmsCode(), e.getMessage(), e);
			throw new RuntimeException("Failed to save user assignment", e);
		}
	}

	@Override
	public boolean releaseUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp) {
		log.info("Enter into releaseUserAssignments:--");
		try {
			String json = objectMapper.writeValueAsString(userDet.getPosting());
			int cnt = jdbcTemplate.update(INSERT_REL_POSTING, userDet.getHrmsCode(), json, approverHrmsCode,
					userDet.getStatus());
			saveOpsLogData(clientIp,approverHrmsCode,"user_release_det","I");
			return cnt > 0;
		} catch (Exception e) {
			log.error("Failed to update assignment for HRMS {}: {}", userDet.getHrmsCode(), e.getMessage(), e);
			throw new RuntimeException("Failed to release user assignment", e);
		}
	}

	@Override
	public boolean updateUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp) {
		try {
			String json = objectMapper.writeValueAsString(userDet.getPosting());
			int cnt = jdbcTemplate.update(UPDATE_POSTING_ASSIGN, json, approverHrmsCode, userDet.getStatus(),
					userDet.getHrmsCode());
			saveOpsLogData(clientIp,approverHrmsCode,"user_assign_det","U");
			return cnt > 0;
		} catch (Exception e) {
			log.error("Failed to update assignment for HRMS {}: {}", userDet.getHrmsCode(), e.getMessage(), e);
			throw new RuntimeException("Failed to update user assignment", e);
		}
	}

	@Override
	public boolean updateUserStatus(String hrmsCode, String status,String approverHrmsCode,String clientIp) {
		try {
			int cnt=jdbcTemplate.update(UPDATE_USER_STATUS, status, hrmsCode);
			saveOpsLogData(clientIp,approverHrmsCode,"user_master","U");
			return cnt > 0;
		}catch (Exception e) {
			log.error("Failed to save assignment for HRMS {}: {}", hrmsCode, e.getMessage(), e);
			throw new RuntimeException("Failed to save user assignment", e);
		}
		
	}

	@Override
	public boolean saveRoleForAssign(String hrmsCode, String roleId,String approverHrmsCode,String clientIp) {
		try {
			int cnt=jdbcTemplate.update(INSERT_USER_ROLE, hrmsCode, roleId);
			saveOpsLogData(clientIp,approverHrmsCode,"user_auth_role","I");
			return cnt > 0;
		}catch (Exception e) {
			log.error("Failed to save assignment for HRMS {}: {}", hrmsCode, e.getMessage(), e);
			throw new RuntimeException("Failed to save user assignment", e);
		}
		
	}

	@Override
	@Transactional(readOnly = true)
	public UserAssignDet fetchAssignedUser(String hrmsCode) {
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("hrmsCode", hrmsCode).addValue("status",
				ACTIVE_STATUS);

		List<UserAssignDet> result = namedJdbcTemplate.query(FETCH_ASSIGNED_USER, params,
				(rs, rowNum) -> mapUserAssignDet(rs));

		return result.stream().findFirst().orElse(null);
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserAssignDet> fetchAllAssignedUserPostingType(String hrmsCode, String type) {
		return jdbcTemplate.query(FETCH_ALL_ASSIGNED_POST_TYPE, (rs, rowNum) -> mapUserAssignDet(rs), ACTIVE_STATUS,
				hrmsCode, type, ACTIVE_STATUS);
	}

	@Override
	@Transactional(readOnly = true)
	public UserAssignDet fetchUserHistory(String hrmsCode) {
		log.info("Enter into fetchUserHistory:--");
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("hrmsCode", hrmsCode);
		List<UserAssignDet> result = namedJdbcTemplate.query(FETCH_USER_HISTORY, params,
				(rs, rowNum) -> mapUserHistoryDet(rs));
		return result.stream().findFirst().orElse(null);
	}

	/**
	 * Maps a ResultSet row to UserAssignDet, and includes only ACTIVE_STATUS
	 * postings/modules.
	 */

	// Map active-only view (filter postings/modules/offices where status = 'A'),
	// return mutable lists
	private UserAssignDet mapUserAssignDet(ResultSet rs) throws SQLException {
		UserAssignDet det = new UserAssignDet();
		det.setHrmsCode(rs.getString("hrms_code"));
		det.setFullName(rs.getString("full_name"));
		det.setEmail(rs.getString("email"));
		det.setPhoneNo(rs.getString("phone_no"));
		det.setBoId(rs.getString("bo_id"));
		det.setDesigName(rs.getString("desig_name"));
		det.setGender(rs.getString("gender"));
		String img = rs.getString("profile_image_url");
		det.setProfileImageUrl(img != null ? fileBaseUrl + img : null);
		det.setApproverHrmsCode(rs.getString("approver_hrms_code"));
		det.setApproverName(rs.getString("approver_name"));
		det.setStatus(rs.getString("status"));

		String postingsJson = rs.getString("postings");
		if (postingsJson != null && !postingsJson.isBlank()) {
			try {
				List<PostingDet> all = objectMapper.readValue(postingsJson, new TypeReference<List<PostingDet>>() {
				});
				List<PostingDet> activePostings = all.stream()
						.filter(p -> ACTIVE_STATUS.equalsIgnoreCase(p.getStatus())).map(p -> {
//							p.setApproverHrmsCode(det.getApproverHrmsCode());
//							p.setApproverName(det.getApproverName());
							if (p.getModules() != null) {
								p.setModules(p.getModules().stream()
										.filter(m -> ACTIVE_STATUS.equalsIgnoreCase(m.getStatus()))
										.collect(Collectors.toCollection(ArrayList::new)));
							} else {
								p.setModules(new ArrayList<>());
							}
							if (p.getOffices() != null) {
								p.setOffices(p.getOffices().stream()
										.filter(o -> ACTIVE_STATUS.equalsIgnoreCase(o.getStatus()))
										.collect(Collectors.toCollection(ArrayList::new)));
							} else {
								p.setOffices(new ArrayList<>());
							}
							return p;
						}).collect(Collectors.toCollection(ArrayList::new));
				det.setPosting(activePostings);
			} catch (Exception e) {
				log.warn("Failed to parse postings JSON for HRMS {}: {}", rs.getString("hrms_code"), e.getMessage());
				det.setPosting(new ArrayList<>());
			}
		} else {
			det.setPosting(new ArrayList<>());
		}
		return det;
	}

	private UserAssignDet mapUserHistoryDet(ResultSet rs) throws SQLException {
		UserAssignDet det = new UserAssignDet();
		det.setHrmsCode(rs.getString("hrms_code"));
		det.setFullName(rs.getString("full_name"));
		det.setEmail(rs.getString("email"));
		det.setPhoneNo(rs.getString("phone_no"));
		det.setBoId(rs.getString("bo_id"));
		det.setDesigName(rs.getString("desig_name"));
		det.setGender(rs.getString("gender"));
		String img = rs.getString("profile_image_url");
		det.setProfileImageUrl(img != null ? fileBaseUrl + img : null);
		det.setApproverHrmsCode(rs.getString("approver_hrms_code"));
		det.setApproverName(rs.getString("approver_name"));
		det.setStatus(rs.getString("status"));

		String postingsJson = rs.getString("postings");
		if (postingsJson != null && !postingsJson.isBlank()) {
			try {
				List<PostingDet> postings = objectMapper.readValue(postingsJson, new TypeReference<List<PostingDet>>() {
				});
				// ensure nested lists are mutable and propagate approver info
				postings = postings.stream().map(p -> {
//					p.setApproverHrmsCode(det.getApproverHrmsCode());
//					p.setApproverName(det.getApproverName());
					if (p.getOffices() == null)
						p.setOffices(new ArrayList<>());
					else if (!(p.getOffices() instanceof ArrayList))
						p.setOffices(new ArrayList<>(p.getOffices()));
					if (p.getModules() == null)
						p.setModules(new ArrayList<>());
					else if (!(p.getModules() instanceof ArrayList))
						p.setModules(new ArrayList<>(p.getModules()));
					return p;
				}).collect(Collectors.toCollection(ArrayList::new));
				det.setPosting(postings);
			} catch (Exception e) {
				log.warn("Failed to parse postings JSON for HRMS {}: {}", rs.getString("hrms_code"), e.getMessage());
				det.setPosting(new ArrayList<>());
			}
		} else {
			det.setPosting(new ArrayList<>());
		}
		return det;
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserAssignDet> fetchUsersByPostingProjectAndOffice(String hrmsCode, List<String> officeCds,
			String officeType, String roleId) {
		log.info("Enter into fetchUsersByPostingProjectAndOffice:---");
		MapSqlParameterSource params = new MapSqlParameterSource().addValue("status", ACTIVE_STATUS)
				.addValue("excludeHrmsCode", hrmsCode).addValue("postingType", "M").addValue("officeType", officeType)
				.addValue("projectId", "1").addValue("roleId", roleId).addValue("officeIds", officeCds);

		return namedJdbcTemplate.query(FETCH_USERS_BY_OFFICE_PROJECT_ROLE, params,
				(rs, rowNum) -> mapUserAssignDet(rs));
	}

	@Override
	@Transactional(readOnly = true)
	public List<UserAssignDet> fetchAllAssignedUsers(String hrmsCode, List<String> officeCds, String type) {
		MapSqlParameterSource params = new MapSqlParameterSource();

		params.addValue("status", ACTIVE_STATUS);
		params.addValue("excludeHrmsCode", hrmsCode);
		params.addValue("postingType", type);
		params.addValue("officeIds", officeCds);

		return namedJdbcTemplate.query(FETCH_OFFICE_WISE_ADD, params, (rs, rowNum) -> mapUserAssignDet(rs));
	}

	@Override
	public void saveOpsLogData(String clintIp, String hrmsCode, String tableNm, String type) {
		jdbcTemplate.update(INSERT_OPS_LOG, hrmsCode,tableNm,type,clintIp);		
	}

	@Override
	public void saveUserNotification(String apprHrmsM, String apprHrms, String hrms,  String msg) {

		int cnt = jdbcTemplate.update(INSERT_NOTIFICATION, apprHrmsM, hrms, apprHrms, msg,"N");
		log.info("Insert successfully:--"+cnt);

	}

	@Override
	@Transactional(readOnly = true)
	public List<String> getUserNotifications(String hrmsCode) {
		return jdbcTemplate.query(GET_NOTIFICATION, (rs, rowNum) -> rs.getString("mess_det"), hrmsCode);
	}

}
