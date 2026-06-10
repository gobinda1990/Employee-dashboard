package comtax.gov.webapp.repo;

import java.util.List;
import java.util.Set;
import com.fasterxml.jackson.databind.JsonNode;
import comtax.gov.webapp.model.AddModuleRequest;
import comtax.gov.webapp.model.EmployeeCountSummary;
import comtax.gov.webapp.model.ResetPasswordRequest;
import comtax.gov.webapp.model.RoleDet;
import comtax.gov.webapp.model.SignupBean;
import comtax.gov.webapp.model.UserProjectRole;
import comtax.gov.webapp.model.common.ChargeDet;
import comtax.gov.webapp.model.common.CircleDet;
import comtax.gov.webapp.model.common.DesignDet;
import comtax.gov.webapp.model.common.OfficeDet;
import comtax.gov.webapp.model.common.UserDet;

public interface CommonUserRepo {
	
	List<UserProjectRole> fetchActiveProjectsAndRoles(String hrmsCode);

	List<UserProjectRole> fetchActiveProjectsAll();
	
    List<JsonNode> fetchAssignedOffices(String hrmsCode) ;
    
    List<String> fetchChargesByCircles(List<String> circleCds);

	UserDet getProfileDetails(String hrms_code);
	
	List<CircleDet> fetchAllCircles();

	List<ChargeDet> fetchAllCharges();
	
	List<OfficeDet> fetchAllOffices();

	List<DesignDet> fetchAllDesignations();
	
	List<RoleDet> fetchAllRoles();
	
	void updateUserProfile(String hrmsCode, UserDet userDet);
	
	void uploadProfileImg(String hrmsCode,String imgUrl);
	
    boolean addModule(AddModuleRequest addModuleRequest);
	
	boolean updateModule(AddModuleRequest addModuleRequest);
	
	EmployeeCountSummary getCountForReport();
	
	Set<String> fetchValidOfficeIds();
	
    Set<String> fetchValidProjectIds();
    
    String passwordFromDb(String hrmSCode);
    
    boolean updatePass(String hrmsCode,ResetPasswordRequest repassReq);
    
    SignupBean getSecurityQs(String hrmsCode);

}
