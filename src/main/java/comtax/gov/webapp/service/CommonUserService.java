package comtax.gov.webapp.service;

import java.util.List;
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

public interface CommonUserService {
	
	List<CircleDet> fetchAllCircles();

	List<ChargeDet> fetchAllCharges();

	List<DesignDet> fetchAllDesignations();

	List<RoleDet> fetchAllRoles();

	List<OfficeDet> fetchAllOffices();
	
	List<UserProjectRole> fetchActiveProjectsAll();
	
    List<UserProjectRole> getActiveProjectsAndRoles(String hrmsCode);
    
    UserDet getProfileDetails(String hrmsCode);
    
    void updateProfile(String hrmsCode, UserDet userDet);
    
    void uploadProfileImg(String hrmsCode, String imgUrl);
    
    UserDet getAssignedOffices(String hrmsCode);
    
    boolean addModule(AddModuleRequest addModuleRequest);
	
	boolean updateModule(AddModuleRequest addModuleRequest);
	
	EmployeeCountSummary getCountForReport();
	
	String passwordFromDb(String hrmsCode);
	
	boolean updatePass(String hrmsCode,ResetPasswordRequest repassReq);
	
	SignupBean getSecurityQs(String hrmsCode);

}
