package comtax.gov.webapp.repo;

import java.util.List;
import comtax.gov.webapp.model.UserAssignDet;
import comtax.gov.webapp.model.common.UserDet;

public interface UserAssignRepo {

    List<UserDet> fetchCommonPoolUsers();
    
    List<UserAssignDet> fetchAllAssignedUsers();
    
    List<UserAssignDet> fetchAllAssignedUsers(String hrmsCode,List<String> officeCds);
    
    List<UserAssignDet> fetchAllAssignedUsers(String hrmsCode,List<String> officeCds,String type);
    
    List<UserAssignDet> fetchAllAssignedUserPostingType(String hrmsCode,String type);
    
    List<UserAssignDet> fetchUsersByPostingProjectAndOffice(String hrmsCode,List<String> officeCds,String officeType,
    		String roleId);

    UserAssignDet fetchAssignedUser(String hrmsCode);
    
    UserAssignDet fetchUserHistory(String hrmsCode);

    boolean saveUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp);

    boolean updateUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp);

    boolean updateUserStatus(String hrmsCode,String status,String approverHrmsCode,String clientIp);
    
    boolean releaseUserAssignments(UserAssignDet userDet, String approverHrmsCode,String clientIp);

    boolean saveRoleForAssign(String hrmsCode, String roleId,String approverHrmsCode,String clientIp); 
    
    void saveOpsLogData(String clintIp,String hrmsCode,String tableNm,String type);
    
    void saveUserNotification(String apprHrmsM,String apprHrms,String hrms,String msg);
    
    List<String> getUserNotifications(String hrmsCode);
    
    
}
