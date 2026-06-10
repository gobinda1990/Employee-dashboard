package comtax.gov.webapp.service;

import java.util.List;
import comtax.gov.webapp.model.OfficeInfo;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.common.UserDet;

public interface UserAssignService {
	
	List<UserDet> fetchCommonPoolUsers();
	
    List<UserAssignDet> fetchAllAssignedUsers(String role,String hrmsCode);
    
    List<UserAssignDet> fetchAllAssignedUsersForAdditional(String hrmsCode,String type,String role);  

    UserAssignDet getUserDet(String hrmsCode);
    
    UserAssignDet getUserHistory(String hrmsCode);
    
    List<OfficeInfo> fetchOfficeNamesForSidebar(String hrmsCode);
    
    public List<String> getUserNotifications(String hrmsCode);
}
