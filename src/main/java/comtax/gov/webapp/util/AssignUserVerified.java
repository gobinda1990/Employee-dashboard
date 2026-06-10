//package comtax.gov.webapp.util;
//
//import comtax.gov.webapp.model.ModuleRow;
//import comtax.gov.webapp.model.OfficeInfo;
//import comtax.gov.webapp.model.PostingDet;
//import comtax.gov.webapp.model.UserAssignRequest;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.util.CollectionUtils;
//import java.util.*;
//
//@Slf4j
//public class AssignUserVerified {
//
//    private AssignUserVerified() {}
//
//    /**
//     * Sanitizes postings by cleaning invalid IDs, trimming strings,
//     * and deduplicating nested lists — DOES NOT merge by postingType::officeType.
//     * Always returns mutable lists (no immutable Collections.emptyList()).
//     */
//    public static void sanitize(UserAssignRequest request,
//                                Set<String> validOffices,
//                                Set<String> validProjects) {
//
//        if (request == null || CollectionUtils.isEmpty(request.getPostings())) {
//            log.warn("Sanitizer: no postings for HRMS {}", request != null ? request.getHrmsCode() : "unknown");
//            // ✅ Return mutable list to avoid UnsupportedOperationException
//            request.setPostings(new ArrayList<>());
//            return;
//        }
//
//        List<PostingDet> cleaned = new ArrayList<>();
//
//        for (PostingDet posting : request.getPostings()) {
//            if (posting == null) continue;
//
//            trimPostingStrings(posting);
//
//            if (!isNotBlank(posting.getPostingType()) || !isNotBlank(posting.getOfficeType())) {
//                log.debug("Sanitizer: removed posting with missing postingType or officeType");
//                continue;
//            }
//
//            // === Clean Offices ===
//            List<OfficeInfo> offices = Optional.ofNullable(posting.getOffices())
//                    .orElseGet(ArrayList::new); // ✅ mutable
//            LinkedHashMap<String, OfficeInfo> officeMap = new LinkedHashMap<>();
//
//            for (OfficeInfo o : offices) {
//                if (o == null || !isNotBlank(o.getOfficeId())) continue;
//                String id = o.getOfficeId().trim();
//                if (!validOffices.contains(id)) {
//                    log.debug("Sanitizer: dropping invalid officeId {} in HRMS {}", id, request.getHrmsCode());
//                    continue;
//                }
//                officeMap.putIfAbsent(id, trimOffice(o));
//            }
//
//            // === Clean Modules ===
//            List<ModuleRow> modules = Optional.ofNullable(posting.getModules())
//                    .orElseGet(ArrayList::new); // ✅ mutable
//            LinkedHashMap<String, ModuleRow> moduleMap = new LinkedHashMap<>();
//
//            for (ModuleRow m : modules) {
//                if (m == null || !isNotBlank(m.getProjectId())) continue;
//                String pid = m.getProjectId().trim();
//                if (!validProjects.contains(pid)) {
//                    log.debug("Sanitizer: dropping invalid projectId {} in HRMS {}", pid, request.getHrmsCode());
//                    continue;
//                }
//                String key = (m.getProjectId() + "::" + (m.getRoleId() != null ? m.getRoleId() : "")).toUpperCase();
//                moduleMap.putIfAbsent(key, trimModule(m));
//            }
//
//            posting.setOffices(officeMap.isEmpty() ? new ArrayList<>() : new ArrayList<>(officeMap.values()));
//            posting.setModules(moduleMap.isEmpty() ? new ArrayList<>() : new ArrayList<>(moduleMap.values()));
//
//            if (!CollectionUtils.isEmpty(posting.getOffices()) || !CollectionUtils.isEmpty(posting.getModules())) {
//                cleaned.add(posting);
//            } else {
//                log.debug("Sanitizer: posting {} cleaned to empty and removed",
//                        posting.getPostingType() + "::" + posting.getOfficeType());
//            }
//        }
//
//        // ✅ Always mutable result
//        request.setPostings(new ArrayList<>(cleaned));
//        log.info("Sanitizer: cleaned postings for HRMS {} → {} postings retained",
//                request.getHrmsCode(), cleaned.size());
//    }
//
//    // === Helpers ===
//    private static void trimPostingStrings(PostingDet p) {
//        if (p.getPostingType() != null) p.setPostingType(p.getPostingType().trim());
//        if (p.getOfficeType() != null) p.setOfficeType(p.getOfficeType().trim());
//    }
//
//    private static OfficeInfo trimOffice(OfficeInfo o) {
//        if (o.getOfficeId() != null) o.setOfficeId(o.getOfficeId().trim());
//        if (o.getOfficeName() != null) o.setOfficeName(o.getOfficeName().trim());
//        if (o.getStatus() != null) o.setStatus(o.getStatus().trim());
//        return o;
//    }
//
//    private static ModuleRow trimModule(ModuleRow m) {
//        if (m.getProjectId() != null) m.setProjectId(m.getProjectId().trim());
//        if (m.getRoleId() != null) m.setRoleId(m.getRoleId().trim());
//        if (m.getRoleName() != null) m.setRoleName(m.getRoleName().trim());
//        if (m.getStatus() != null) m.setStatus(m.getStatus().trim());
//        return m;
//    }
//
//    private static boolean isNotBlank(String v) {
//        return v != null && !v.trim().isEmpty();
//    }
//}

package comtax.gov.webapp.util;

import comtax.gov.webapp.model.ModuleRow;
import comtax.gov.webapp.model.OfficeInfo;
import comtax.gov.webapp.model.PostingDet;
import comtax.gov.webapp.model.UserAssignRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.CollectionUtils;

import java.util.*;

@Slf4j
public class AssignUserVerified {

    private AssignUserVerified() {}

    /**
     * ✅ Production-Ready Sanitizer
     * - Removes invalid/null IDs
     * - Trims strings and cleans nested fields
     * - Deduplicates by officeId and projectId::roleId
     * - Always returns mutable lists (avoids UnsupportedOperationException)
     * - DOES NOT merge by postingType::officeType
     */
    public static void sanitize(UserAssignRequest request,
                                Set<String> validOffices,
                                Set<String> validProjects) {

        if (request == null || CollectionUtils.isEmpty(request.getPostings())) {
            log.warn("Sanitizer: no postings for HRMS {}", request != null ? request.getHrmsCode() : "unknown");
            request.setPostings(new ArrayList<>()); // ✅ always mutable
            return;
        }

        List<PostingDet> cleaned = new ArrayList<>();

        for (PostingDet posting : request.getPostings()) {
            if (posting == null) continue;

            trimPostingStrings(posting);

            // Skip incomplete postings
            if (!isNotBlank(posting.getPostingType()) || !isNotBlank(posting.getOfficeType())) {
                log.debug("Sanitizer: removed posting with missing postingType or officeType");
                continue;
            }

            // === 🧩 Clean Offices ===
            List<OfficeInfo> offices = Optional.ofNullable(posting.getOffices())
                    .orElseGet(ArrayList::new); // always mutable
            LinkedHashMap<String, OfficeInfo> officeMap = new LinkedHashMap<>();

            for (OfficeInfo o : offices) {
                if (o == null) continue;

                String id = safeTrim(o.getOfficeId());
                String name = safeTrim(o.getOfficeName());
                o.setOfficeId(id);
                o.setOfficeName(name);

                if (!isNotBlank(id)) {
                    log.debug("Sanitizer: skipped office with null/blank ID (name={}) in HRMS {}", name, request.getHrmsCode());
                    continue;
                }
                if (!validOffices.contains(id)) {
                    log.debug("Sanitizer: invalid officeId={} skipped for HRMS {}", id, request.getHrmsCode());
                    continue;
                }
                officeMap.putIfAbsent(id, trimOffice(o));
            }

            // === 🧩 Clean Modules ===
            List<ModuleRow> modules = Optional.ofNullable(posting.getModules())
                    .orElseGet(ArrayList::new); // always mutable
            LinkedHashMap<String, ModuleRow> moduleMap = new LinkedHashMap<>();

            for (ModuleRow m : modules) {
                if (m == null) continue;

                String pid = safeTrim(m.getProjectId());
                String rid = safeTrim(m.getRoleId());
                String pname = safeTrim(m.getProjectName());
                String rname = safeTrim(m.getRoleName());

                m.setProjectId(pid);
                m.setRoleId(rid);
                m.setProjectName(pname);
                m.setRoleName(rname);

                if (!isNotBlank(pid)) {
                    log.debug("Sanitizer: skipped module with null/blank projectId (roleId={}) in HRMS {}", rid, request.getHrmsCode());
                    continue;
                }
                if (!validProjects.contains(pid)) {
                    log.debug("Sanitizer: invalid projectId={} skipped for HRMS {}", pid, request.getHrmsCode());
                    continue;
                }

                // Deduplicate on (projectId::roleId)
                String key = (pid + "::" + (rid != null ? rid : "")).toUpperCase();
                moduleMap.putIfAbsent(key, trimModule(m));
            }

            // ✅ Assign cleaned lists (always mutable)
            posting.setOffices(new ArrayList<>(officeMap.values()));
            posting.setModules(new ArrayList<>(moduleMap.values()));

            // Add only if posting has valid content
            if (!CollectionUtils.isEmpty(posting.getOffices()) || !CollectionUtils.isEmpty(posting.getModules())) {
                cleaned.add(posting);
            } else {
                log.debug("Sanitizer: posting {}::{} removed (no valid office/module)",
                        posting.getPostingType(), posting.getOfficeType());
            }
        }

        // ✅ Final result always mutable
        request.setPostings(new ArrayList<>(cleaned));
        log.info("Sanitizer: cleaned postings for HRMS {} → {} valid postings retained",
                request.getHrmsCode(), cleaned.size());
    }

    // === 🔧 Helpers ===
    private static void trimPostingStrings(PostingDet p) {
        if (p.getPostingType() != null) p.setPostingType(p.getPostingType().trim());
        if (p.getOfficeType() != null) p.setOfficeType(p.getOfficeType().trim());
    }

    private static String safeTrim(String value) {
        return value == null ? null : value.trim();
    }

    private static OfficeInfo trimOffice(OfficeInfo o) {
        if (o == null) return new OfficeInfo();
        o.setOfficeId(safeTrim(o.getOfficeId()));
        o.setOfficeName(safeTrim(o.getOfficeName()));
        o.setStatus(safeTrim(o.getStatus()));
        o.setActiveDt(safeTrim(o.getActiveDt()));
        o.setInActiveDt(safeTrim(o.getInActiveDt()));
        return o;
    }

    private static ModuleRow trimModule(ModuleRow m) {
        if (m == null) return new ModuleRow();
        m.setProjectId(safeTrim(m.getProjectId()));
        m.setProjectName(safeTrim(m.getProjectName()));
        m.setRoleId(safeTrim(m.getRoleId()));
        m.setRoleName(safeTrim(m.getRoleName()));
        m.setStatus(safeTrim(m.getStatus()));
        m.setActiveDt(safeTrim(m.getActiveDt()));
        m.setInActiveDt(safeTrim(m.getInActiveDt()));
        return m;
    }

    private static boolean isNotBlank(String v) {
        return v != null && !v.trim().isEmpty();
    }
}