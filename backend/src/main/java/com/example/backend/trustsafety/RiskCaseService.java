package com.example.backend.trustsafety;
import com.example.backend.audit.AdminAuditService; import com.example.backend.admin.AccountEnforcementService; import com.example.backend.common.exception.ResourceNotFoundException; import com.example.backend.notification.*; import com.example.backend.role.*; import com.example.backend.trustsafety.dto.TrustSafetyDtos.*; import com.example.backend.user.*; import jakarta.servlet.http.HttpServletRequest; import org.springframework.security.oauth2.jwt.Jwt; import org.springframework.stereotype.Service; import org.springframework.transaction.annotation.Transactional; import java.time.*; import java.time.format.DateTimeFormatter; import java.util.*;
@Service public class RiskCaseService {
 private static final List<RiskCaseStatus> ACTIVE=List.of(RiskCaseStatus.OPEN,RiskCaseStatus.UNDER_REVIEW,RiskCaseStatus.ESCALATED);
 private final RiskCaseRepository cases; private final RiskSignalRepository signals; private final UserSafetyReportRepository reports; private final RiskCaseEventRepository events; private final RiskCaseLinkRepository links; private final UserRepository users; private final NotificationService notifications; private final AdminAuditService audit; private final RiskProperties properties; private final AccountEnforcementService enforcement;
 public RiskCaseService(RiskCaseRepository c,RiskSignalRepository s,UserSafetyReportRepository r,RiskCaseEventRepository e,RiskCaseLinkRepository l,UserRepository u,NotificationService n,AdminAuditService a,RiskProperties p,AccountEnforcementService enforcement){cases=c;signals=s;reports=r;events=e;links=l;users=u;notifications=n;audit=a;properties=p;this.enforcement=enforcement;}
 @Transactional public RiskCase recordSignal(Long subjectUserId,RiskDomain domain,RiskSeverity severity,String signalType,String subjectEntityType,String subjectEntityId,String sourceType,String sourceId,String summary,String details,String dedupKey){
  if(signals.existsByDeduplicationKey(dedupKey)) return cases.findFirstBySubjectUserIdAndPrimaryDomainAndStatusInAndCreatedAtAfterOrderByUpdatedAtDesc(subjectUserId,domain,ACTIVE,Instant.now().minus(Duration.ofDays(properties.consolidationWindowDays))).orElse(null);
  User subject=users.findWithRolesById(subjectUserId).orElseThrow(()->new ResourceNotFoundException("Risk subject not found."));
  RiskCase riskCase=cases.findFirstBySubjectUserIdAndPrimaryDomainAndStatusInAndCreatedAtAfterOrderByUpdatedAtDesc(subjectUserId,domain,ACTIVE,Instant.now().minus(Duration.ofDays(properties.consolidationWindowDays))).orElseGet(()->open(subject,domain,severity,subjectEntityType,subjectEntityId,summary));
  if(severity.ordinal()>riskCase.getSeverity().ordinal()) riskCase.setSeverity(severity);
  RiskSignal signal=new RiskSignal();signal.setRiskCase(riskCase);signal.setSignalType(signalType);signal.setSeverity(severity);signal.setSubjectUser(subject);signal.setSubjectEntityType(subjectEntityType);signal.setSubjectEntityId(subjectEntityId);signal.setSourceEntityType(sourceType);signal.setSourceEntityId(sourceId);signal.setSummary(summary);signal.setDetails(details);signal.setDeduplicationKey(dedupKey);signals.save(signal);event(riskCase,"SIGNAL_ADDED",null,signalType+": "+summary,null,null); link(riskCase,sourceType,sourceId);
  if(severity==RiskSeverity.HIGH||severity==RiskSeverity.CRITICAL) notifyAdmins(riskCase,"High-priority risk case",dedupKey+":admins"); return riskCase;
 }
 @Transactional public void reportLinked(RiskCase c,UserSafetyReport report){event(c,"REPORT_LINKED",report.getReporter(),"Report "+report.getReportNumber()+" linked.",null,null);link(c,report.getReportedEntityType(),report.getReportedEntityId());long unique=reports.countDistinctReportersByCaseId(c.getId());if(unique>=properties.uniqueReportersHigh&&c.getSeverity().ordinal()<RiskSeverity.HIGH.ordinal()){c.setSeverity(RiskSeverity.HIGH);notifyAdmins(c,"Multiple independent safety reports", "case:"+c.getId()+":unique-reporters-high");}}
 @Transactional(readOnly=true) public List<CaseSummaryResponse> list(RiskCaseStatus status,RiskSeverity severity,RiskDomain domain,RoleName role,String search){return cases.findTop500ByOrderByCreatedAtDesc().stream().filter(c->status==null||c.getStatus()==status).filter(c->severity==null||c.getSeverity()==severity).filter(c->domain==null||c.getPrimaryDomain()==domain).filter(c->role==null||c.getSubjectRole()==role).filter(c->search==null||search.isBlank()||haystack(c).contains(search.toLowerCase())).map(this::summary).toList();}
 @Transactional(readOnly=true) public CaseDetailResponse detail(Long id){RiskCase c=get(id);return new CaseDetailResponse(summary(c),signals.findByRiskCaseIdOrderByCreatedAtAscIdAsc(id).stream().map(s->new SignalResponse(s.getId(),s.getSignalType(),s.getSeverity(),s.getSubjectEntityType(),s.getSubjectEntityId(),s.getSourceEntityType(),s.getSourceEntityId(),s.getSummary(),s.getDetails(),s.getCreatedAt())).toList(),reports.findByRiskCaseIdOrderByCreatedAtAscIdAsc(id).stream().map(this::adminReport).toList(),events.findByRiskCaseIdOrderByCreatedAtAscIdAsc(id).stream().map(e->new CaseEventResponse(e.getId(),e.getEventType(),e.getActor()==null?null:e.getActor().getId(),e.getNote(),e.getOldStatus(),e.getNewStatus(),e.getCreatedAt())).toList(),links.findByRiskCaseIdOrderByIdAsc(id).stream().map(l->new CaseLinkResponse(l.getEntityType(),l.getEntityId())).toList(),c.getAssignedAdmin()==null?null:c.getAssignedAdmin().getEmail(),c.getResolutionCode(),c.getResolutionNote());}
 @Transactional(readOnly=true) public DashboardSummary dashboard(){Instant month=Instant.now().minus(Duration.ofDays(30));long confirmed=cases.findTop500ByOrderByCreatedAtDesc().stream().filter(c->c.getStatus()==RiskCaseStatus.RESOLVED&&violation(c.getResolutionCode())).count();Map<LocalDate,long[]> points=new TreeMap<>();for(int i=29;i>=0;i--)points.put(LocalDate.now(ZoneOffset.UTC).minusDays(i),new long[3]);cases.findByCreatedAtAfterOrderByCreatedAtAsc(month).forEach(c->{long[] p=points.get(c.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate());if(p!=null){p[0]++;if(c.getSeverity()==RiskSeverity.HIGH||c.getSeverity()==RiskSeverity.CRITICAL)p[1]++;}});reports.findTop500ByOrderByCreatedAtDesc().stream().filter(r->r.getCreatedAt()!=null&&r.getCreatedAt().isAfter(month)).forEach(r->{long[] p=points.get(r.getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate());if(p!=null)p[2]++;});return new DashboardSummary(cases.countByStatusIn(ACTIVE),cases.countByStatusInAndSeverityIn(ACTIVE,List.of(RiskSeverity.HIGH,RiskSeverity.CRITICAL)),reports.countByCreatedAtAfter(month),cases.countByPrimaryDomainInAndCreatedAtAfter(List.of(RiskDomain.PAYMENT,RiskDomain.REFUND),month),confirmed,points.entrySet().stream().map(e->new TrendPoint(e.getKey().toString(),e.getValue()[0],e.getValue()[1],e.getValue()[2])).toList());}
 @Transactional public CaseDetailResponse transition(Long id,RiskCaseStatus target,CaseActionRequest req,Jwt jwt,HttpServletRequest http){RiskCase c=get(id);RiskCaseStatus old=c.getStatus();if(target==RiskCaseStatus.UNDER_REVIEW&&old!=RiskCaseStatus.OPEN)throw invalid(old,target);if(target==RiskCaseStatus.ESCALATED&&!ACTIVE.contains(old))throw invalid(old,target);if((target==RiskCaseStatus.RESOLVED||target==RiskCaseStatus.DISMISSED)&&!ACTIVE.contains(old))throw invalid(old,target);if(target==RiskCaseStatus.RESOLVED&&req.resolutionCode()==null)throw new IllegalArgumentException("Resolution code is required.");c.setStatus(target);Instant now=Instant.now();if(target==RiskCaseStatus.UNDER_REVIEW){c.setReviewedAt(now);c.setAssignedAdmin(users.findById(Long.valueOf(jwt.getSubject())).orElse(null));}if(target==RiskCaseStatus.ESCALATED&&c.getSeverity().ordinal()<RiskSeverity.HIGH.ordinal())c.setSeverity(RiskSeverity.HIGH);if(target==RiskCaseStatus.RESOLVED){
 c.setResolvedAt(now);
 c.setResolutionCode(req.resolutionCode());
 c.setResolutionNote(req.note().trim());

 if(req.resolutionCode()==RiskResolutionCode.ACCOUNT_RESTRICTED){
  User subject=c.getSubjectUser();

  enforcement.restrict(
   subject.getId(),
   "Trust & Safety case "+c.getCaseNumber()+": "+req.note().trim()
  );

  event(
   c,
   "ACCOUNT_RESTRICTED",
   users.findById(Long.valueOf(jwt.getSubject())).orElse(null),
   "Subject account restricted from starting new commercial activity.",
   null,
   null
  );

  audit.record(
   jwt,
   http,
   "USER_ACCOUNT_RESTRICT",
   "USER",
   subject.getId(),
   Map.of("commercialRestriction","NONE"),
   Map.of("commercialRestriction","RESTRICTED"),
   AdminAuditService.metadata(
    "caseNumber",c.getCaseNumber(),
    "resolutionCode",req.resolutionCode(),
    "reason",req.note().trim()
   )
  );
 }

 if(req.resolutionCode()==RiskResolutionCode.ACCOUNT_SUSPENDED){
  User subject=c.getSubjectUser();
  UserStatus previousStatus=subject.getStatus();

  User suspended=enforcement.suspend(
   subject.getId(),
   "Trust & Safety case "+c.getCaseNumber()+": "+req.note().trim()
  );

  event(
   c,
   "ACCOUNT_SUSPENDED",
   users.findById(Long.valueOf(jwt.getSubject())).orElse(null),
   "Subject account changed from "+previousStatus+" to "+suspended.getStatus()+".",
   null,
   null
  );

  audit.record(
   jwt,
   http,
   "USER_ACCOUNT_SUSPEND",
   "USER",
   subject.getId(),
   Map.of("status",previousStatus),
   Map.of("status",suspended.getStatus()),
   AdminAuditService.metadata(
    "caseNumber",c.getCaseNumber(),
    "resolutionCode",req.resolutionCode(),
    "reason",req.note().trim()
   )
  );
 }
}if(target==RiskCaseStatus.DISMISSED){c.setDismissedAt(now);c.setResolutionCode(RiskResolutionCode.NO_VIOLATION);c.setResolutionNote(req.note().trim());}event(c,target==RiskCaseStatus.UNDER_REVIEW?"REVIEW_STARTED":target.name(),users.findById(Long.valueOf(jwt.getSubject())).orElse(null),req.note(),old,target);String action="RISK_CASE_"+(target==RiskCaseStatus.UNDER_REVIEW?"REVIEW":target.name());audit.record(jwt,http,action,"RISK_CASE",c.getId(),Map.of("status",old),Map.of("status",target,"resolution",String.valueOf(c.getResolutionCode())),AdminAuditService.metadata("caseNumber",c.getCaseNumber(),"subjectUserId",c.getSubjectUser().getId(),"note",req.note()));updateReports(c,target);return detail(id);}
 @Transactional(readOnly=true) public List<AdminReportResponse> adminReports(){return reports.findTop500ByOrderByCreatedAtDesc().stream().map(this::adminReport).toList();}
 private RiskCase open(User subject,RiskDomain domain,RiskSeverity severity,String entityType,String entityId,String summary){RiskCase c=new RiskCase();c.setCaseNumber("RSK-"+LocalDate.now(ZoneOffset.UTC).format(DateTimeFormatter.BASIC_ISO_DATE)+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase());c.setStatus(RiskCaseStatus.OPEN);c.setSeverity(severity);c.setPrimaryDomain(domain);c.setSubjectUser(subject);c.setSubjectRole(role(subject));c.setSubjectEntityType(entityType);c.setSubjectEntityId(entityId);c.setSummary(summary);c.setOpenedAt(Instant.now());c=cases.saveAndFlush(c);event(c,"CASE_OPENED",null,"Case opened from evidence.",null,RiskCaseStatus.OPEN);return c;}
 private void updateReports(RiskCase c,RiskCaseStatus target){for(UserSafetyReport r:reports.findByRiskCaseIdOrderByCreatedAtAscIdAsc(c.getId())){if(target==RiskCaseStatus.UNDER_REVIEW){r.setStatus(SafetyReportStatus.UNDER_REVIEW);r.setReviewedAt(Instant.now());notifyReporter(r,"Report under review","Your safety report is being reviewed.","review");}else if(target==RiskCaseStatus.RESOLVED||target==RiskCaseStatus.DISMISSED){r.setStatus(target==RiskCaseStatus.RESOLVED?SafetyReportStatus.RESOLVED:SafetyReportStatus.DISMISSED);r.setResolvedAt(Instant.now());notifyReporter(r,"Report reviewed","Your safety report has been reviewed. Thank you for helping keep NexaMarket safe.","complete");}}}
 private void notifyReporter(UserSafetyReport r,String title,String message,String state){notifications.notifyUser(r.getReporter().getId(),NotificationType.SYSTEM,NotificationSeverity.INFO,title,message,"SAFETY_REPORT",r.getId().toString(),"/safety/reports",null,"safety-report:"+r.getId()+":"+state);}
 private void notifyAdmins(RiskCase c,String title,String key){notifications.notifyActiveAdmins(NotificationType.SYSTEM,c.getSeverity()==RiskSeverity.CRITICAL?NotificationSeverity.ERROR:NotificationSeverity.WARNING,title,c.getCaseNumber()+" requires Trust & Safety review.","RISK_CASE",c.getId().toString(),"/admin/trust-safety/cases/"+c.getId(),null,key);}
 private void event(RiskCase c,String type,User actor,String note,RiskCaseStatus old,RiskCaseStatus next){RiskCaseEvent e=new RiskCaseEvent();e.setRiskCase(c);e.setEventType(type);e.setActor(actor);e.setNote(note);e.setOldStatus(old);e.setNewStatus(next);events.save(e);}
 private void link(RiskCase c,String type,String id){if(type==null||id==null||links.existsByRiskCaseIdAndEntityTypeAndEntityId(c.getId(),type,id))return;RiskCaseLink l=new RiskCaseLink();l.setRiskCase(c);l.setEntityType(type);l.setEntityId(id);links.save(l);}
 private CaseSummaryResponse summary(RiskCase c){return new CaseSummaryResponse(c.getId(),c.getCaseNumber(),c.getStatus(),c.getSeverity(),c.getPrimaryDomain(),c.getSubjectUser().getId(),c.getSubjectUser().getEmail(),c.getSubjectRole(),c.getSubjectEntityType(),c.getSubjectEntityId(),c.getSummary(),signals.countByRiskCaseId(c.getId()),reports.countByRiskCaseId(c.getId()),reports.countDistinctReportersByCaseId(c.getId()),c.getOpenedAt(),c.getUpdatedAt());}
 private AdminReportResponse adminReport(UserSafetyReport r){return new AdminReportResponse(r.getId(),r.getReportNumber(),r.getReporter().getId(),r.getReporter().getEmail(),r.getReportedUser().getId(),r.getReportedUser().getEmail(),r.getReportedEntityType(),r.getReportedEntityId(),r.getReasonCode(),r.getDescription(),r.getStatus(),r.getRiskCase()==null?null:r.getRiskCase().getId(),r.getRiskCase()==null?null:r.getRiskCase().getCaseNumber(),r.getCreatedAt());}
 private RiskCase get(Long id){return cases.findById(id).orElseThrow(()->new ResourceNotFoundException("Risk case not found."));} private String haystack(RiskCase c){return (c.getCaseNumber()+" "+c.getSubjectUser().getEmail()+" "+c.getSummary()+" "+c.getSubjectEntityId()).toLowerCase();} private RoleName role(User u){for(RoleName r:List.of(RoleName.SELLER,RoleName.AGENT,RoleName.BUYER,RoleName.ADMIN))if(u.getRoles().stream().anyMatch(x->x.getName()==r))return r;return null;} private boolean violation(RiskResolutionCode c){return c!=null&&!List.of(RiskResolutionCode.NO_VIOLATION,RiskResolutionCode.PAYMENT_ISSUE).contains(c);} private IllegalStateException invalid(Object a,Object b){return new IllegalStateException("Invalid risk case transition: "+a+" -> "+b+".");}
}
