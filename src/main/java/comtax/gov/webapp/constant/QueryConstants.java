package comtax.gov.webapp.constant;

/**
 * Central repository for all static SQL queries and system constants. Improves
 * maintainability and reuse across repositories.
 */
public final class QueryConstants {

	private QueryConstants() {
	}

	// ==========================================================
	public static final String ACTIVE_STATUS = "A";
	public static final String INACTIVE_STATUS = "I";

	// ==========================================================
	public static final String DATE_FORMAT_DDMMYYYY = "dd/MM/yyyy";

	

	// ======================Assign and Release details=================
	public static final String INSERT_POSTING_ASSIGN = "INSERT INTO user_assign_det (hrms_code, postings, approver_hrms_code, status, "
			+ " log_dt) VALUES (?, ?::jsonb, ?, ?, now()) " + " ON CONFLICT (hrms_code) " + " DO UPDATE SET "
			+ " postings = EXCLUDED.postings, approver_hrms_code = EXCLUDED.approver_hrms_code,"
			+ " status=EXCLUDED.status,log_dt = now()";

	public static final String UPDATE_POSTING_ASSIGN = "UPDATE user_assign_det SET postings = ?::jsonb, "
			+ " approver_hrms_code = ?,status=? WHERE hrms_code = ? ";

	public static final String UPDATE_USER_STATUS = "UPDATE user_master SET usr_status_cd=? WHERE hrms_code=?";

	public static final String INSERT_USER_ROLE = "INSERT INTO user_auth_role (hrms_code, role_id) VALUES (?, ?) "
			+ " ON CONFLICT (hrms_code) " + " DO UPDATE SET role_id = EXCLUDED.role_id";

	public static final String INSERT_REL_POSTING = "INSERT INTO user_release_det (hrms_code, postings, rel_hrms_code, "
			+ " status) VALUES (?, ?::jsonb, ?, ?)";
	
	public static final String INSERT_NOTIFICATION = " INSERT INTO user_notification(hrms_code,user_hrms_code,additional_admin_hrms,"
			+ " mess_det,is_read) VALUES (?, ?, ?, ?, ?)";
	
	public static final String GET_NOTIFICATION = " SELECT mess_det  FROM acs_mast.user_notification WHERE hrms_code = ? "
			+ "  ORDER BY log_dt DESC ";

	// ==========================================================

	// Query for all commonpool users............
	public static final String FETCH_USER_ALL = " WITH last_inactive_posting AS ( SELECT ua.hrms_code,posting AS last_posting, "
			+ "  to_date(posting ->> 'inActiveDt', 'DD/MM/YYYY') AS posting_inactivedt FROM user_assign_det ua "
			+ "  CROSS JOIN LATERAL (SELECT p AS posting  FROM jsonb_array_elements(ua.postings) AS p "
			+ "  WHERE (p ->> 'status') = 'I' ORDER BY to_date(p ->> 'inActiveDt', 'DD/MM/YYYY') DESC LIMIT 1) lp) "
			+ "  SELECT  um.hrms_code AS hrmsCode,um.full_name AS fullName,um.email AS email,um.phone_no AS phoneNo, "
			+ "  d.designation AS desigName,um.gpf_no AS gpfNo,um.pan_no AS panNo, um.bo_id AS boId,um.gender, "
			+ "  upi.img_url AS profileImageUrl," + "  array_agg(DISTINCT office ->> 'officeName') "
			+ "  FILTER (WHERE office ->> 'officeName' IS NOT NULL) AS inactiveOffices,"
			+ "  to_char(MAX(lip.posting_inactivedt), 'DD/MM/YYYY') AS lastInactiveDate "
			+ "  FROM user_master um LEFT JOIN designation_cd d ON um.desig_cd = d.desig_cd "
			+ "  LEFT JOIN user_profile_img upi ON um.hrms_code = upi.hrms_code LEFT JOIN user_assign_det ua "
			+ "  ON ua.hrms_code = um.hrms_code LEFT JOIN last_inactive_posting lip ON lip.hrms_code = um.hrms_code "
			+ "  LEFT JOIN LATERAL (SELECT o AS office FROM jsonb_array_elements(COALESCE(lip.last_posting -> 'offices', '[]'::jsonb)) AS o "
			+ "  WHERE (o ->> 'status') = 'I') AS office ON TRUE WHERE um.usr_status_cd = :usrStatusCd "
			+ "  GROUP BY um.hrms_code, um.full_name, um.email, um.phone_no, d.designation,um.gpf_no, um.pan_no, "
			+ "  um.bo_id, um.gender, upi.img_url, ua.status ORDER BY um.hrms_code";

	// Query for all Assigned Users for Super Admin...................
	public static final String FETCH_ALL_ASSIGNED_USER = "SELECT upa.hrms_code, upa.postings, upa.approver_hrms_code, "
			+ " approver.full_name AS approver_name, upa.status, um.full_name, um.email, um.phone_no, "
			+ " um.bo_id, d.designation AS desig_name,um.gender, upi.img_url AS profile_image_url "
			+ " FROM user_assign_det upa INNER JOIN user_master um ON upa.hrms_code = um.hrms_code "
			+ " LEFT JOIN user_master approver ON upa.approver_hrms_code = approver.hrms_code "
			+ " LEFT JOIN designation_cd d ON um.desig_cd = d.desig_cd LEFT JOIN user_profile_img upi ON "
			+ " um.hrms_code = upi.hrms_code WHERE upa.status = ? ORDER BY um.hrms_code";

	// Query for Assigned Users Hrms code Wise...................
	public static final String FETCH_ASSIGNED_USER = "SELECT upa.hrms_code, upa.postings, upa.approver_hrms_code, "
			+ " approver.full_name AS approver_name, upa.status, um.full_name, um.email, um.phone_no, um.bo_id, "
			+ " d.designation AS desig_name,um.gender, upi.img_url AS profile_image_url "
			+ " FROM user_assign_det upa INNER JOIN user_master um ON "
			+ " upa.hrms_code = um.hrms_code LEFT JOIN user_master approver ON "
			+ " upa.approver_hrms_code = approver.hrms_code LEFT JOIN designation_cd d ON "
			+ " um.desig_cd = d.desig_cd LEFT JOIN user_profile_img upi ON um.hrms_code = upi.hrms_code "
			+ " WHERE (upa.status = :status) AND (upa.hrms_code = :hrmsCode) ORDER BY um.hrms_code";

	// Query for Assigned Users both Active and Inactive Hrms code
	// Wise...................
	public static final String FETCH_USER_HISTORY = "SELECT um.hrms_code,upa.postings,upa.approver_hrms_code,"
			+ " approver.full_name AS approver_name,upa.status, um.full_name, um.email, um.phone_no, um.bo_id,"
			+ " d.designation AS desig_name,um.gender,upi.img_url AS profile_image_url FROM user_master um "
			+ " LEFT JOIN user_assign_det upa ON um.hrms_code = upa.hrms_code "
			+ " LEFT JOIN user_master approver ON upa.approver_hrms_code = approver.hrms_code "
			+ " LEFT JOIN designation_cd d ON um.desig_cd = d.desig_cd LEFT JOIN user_profile_img upi "
			+ " ON um.hrms_code = upi.hrms_code WHERE um.hrms_code = :hrmsCode ORDER BY um.hrms_code";

	// Query for Assigned Users PostingType(M or A) Wise...................
	public static final String FETCH_ALL_ASSIGNED_POST_TYPE = "SELECT upa.hrms_code, upa.postings, upa.approver_hrms_code, "
			+ " approver.full_name AS approver_name, upa.status, um.full_name, um.email, um.phone_no, "
			+ " um.bo_id, d.designation AS desig_name,um.gender, upi.img_url AS profile_image_url "
			+ " FROM user_assign_det upa INNER JOIN user_master um ON "
			+ " upa.hrms_code = um.hrms_code LEFT JOIN user_master approver ON "
			+ " upa.approver_hrms_code = approver.hrms_code LEFT JOIN designation_cd d ON "
			+ " um.desig_cd = d.desig_cd LEFT JOIN user_profile_img upi ON um.hrms_code = upi.hrms_code "
			+ " WHERE upa.status = ? AND  upa.hrms_code <> ? AND " + " EXISTS "
			+ " (SELECT 1 FROM jsonb_array_elements(upa.postings) elem WHERE elem ->> 'postingType' = ? "
			+ "  AND elem ->> 'status' = ? ) ORDER BY um.hrms_code";
	
	public static final String FETCH_OFFICE_WISE_ADD="SELECT  upa.hrms_code,upa.postings,upa.approver_hrms_code, "
			+ " approver.full_name AS approver_name,upa.status,um.full_name,um.email,um.phone_no,um.bo_id, "
			+ " d.designation AS desig_name,um.gender,upi.img_url AS profile_image_url FROM user_assign_det upa "
			+ " INNER JOIN user_master um "
			+ " ON upa.hrms_code = um.hrms_code "
			+ " LEFT JOIN user_master approver "
			+ " ON upa.approver_hrms_code = approver.hrms_code "
			+ " LEFT JOIN designation_cd d "
			+ " ON um.desig_cd = d.desig_cd "
			+ " LEFT JOIN user_profile_img upi "
			+ " ON um.hrms_code = upi.hrms_code "
			+ " WHERE "
			+ " upa.status = :status "
			+ " AND upa.hrms_code <> :excludeHrmsCode "
			+ " AND EXISTS (SELECT 1 FROM jsonb_array_elements(upa.postings) elem "
			+ " WHERE elem ->> 'postingType' = :postingType AND elem ->> 'status' = :status ) "
			+ " AND EXISTS (SELECT 1 FROM jsonb_array_elements(upa.postings) AS posting_item, "
			+ " jsonb_array_elements(posting_item->'offices') AS office_item "
			+ " WHERE office_item->>'officeId' IN (:officeIds)) "
			+ " ORDER BY um.hrms_code";
	// Query for Assigned Users OfficeIds Wise...................
	public static final String FETCH_ALL_OFFICE_USER ="SELECT upa.hrms_code, upa.postings, upa.approver_hrms_code, " 
			+ " approver.full_name AS approver_name, upa.status, um.full_name, um.email, um.phone_no, um.bo_id, " 
			+ " d.designation AS desig_name, um.gender, upi.img_url AS profile_image_url " 
			+ " FROM user_assign_det upa " 
			+ " INNER JOIN user_master um ON upa.hrms_code = um.hrms_code " 
			+ " LEFT JOIN user_master approver ON upa.approver_hrms_code = approver.hrms_code " 
			+ " LEFT JOIN designation_cd d ON um.desig_cd = d.desig_cd " 
			+ " LEFT JOIN user_profile_img upi ON um.hrms_code = upi.hrms_code "
			+ " WHERE upa.status = :status " 
			+ " AND upa.hrms_code <> :excludeHrmsCode " 
			+ " AND EXISTS (SELECT 1 FROM jsonb_array_elements(upa.postings) AS posting_item, " 
			+ " jsonb_array_elements(posting_item->'offices') AS office_item " 
			+ " WHERE office_item->>'officeId' IN (:officeIds) " 
			+ " AND posting_item->>'status' = 'A' AND office_item->>'status' = 'A' " 
			+ ") ORDER BY um.hrms_code";
	
	public static final String FETCH_USERS_BY_OFFICE_PROJECT_ROLE =
		    "SELECT upa.hrms_code, upa.postings, upa.approver_hrms_code, " +
		    "approver.full_name AS approver_name, upa.status, um.full_name, um.email, um.phone_no, " +
		    "um.bo_id, d.designation AS desig_name, um.gender, upi.img_url AS profile_image_url " +
		    "FROM user_assign_det upa " +
		    "INNER JOIN user_master um ON upa.hrms_code = um.hrms_code " +
		    "LEFT JOIN user_master approver ON upa.approver_hrms_code = approver.hrms_code " +
		    "LEFT JOIN designation_cd d ON um.desig_cd = d.desig_cd " +
		    "LEFT JOIN user_profile_img upi ON um.hrms_code = upi.hrms_code " +
		    "WHERE upa.status = :status AND upa.hrms_code <> :excludeHrmsCode " +
		    "AND EXISTS ( " +
		    "   SELECT 1 FROM jsonb_array_elements(upa.postings) AS posting, " +
		    "   jsonb_array_elements(posting -> 'offices') AS office_item, " +
		    "   jsonb_array_elements(posting -> 'modules') AS module_item " +
		    "   WHERE posting ->> 'postingType' = :postingType " +
		    "   AND posting ->> 'officeType' = :officeType " +
		    "   AND module_item ->> 'projectId' = :projectId " +
		    "   AND module_item ->> 'roleId' = :roleId " +
		    "   AND office_item ->> 'officeId' IN (:officeIds) " +
		    "   AND posting ->> 'status' = 'A' " +
		    "   AND module_item ->> 'status' = 'A' " +
		    "   AND office_item ->> 'status' = 'A' " +
		    ") " +
		    "ORDER BY um.hrms_code";		

}