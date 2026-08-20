package com.example.backend.trustsafety.dto;
import com.example.backend.role.RoleName; import com.example.backend.trustsafety.*; import jakarta.validation.constraints.*; import java.time.Instant; import java.util.*;
public final class TrustSafetyDtos { private TrustSafetyDtos(){}
 public record CreateReportRequest(@NotBlank String reportedEntityType,@NotBlank String reportedEntityId,@NotNull SafetyReportReason reasonCode,@NotBlank @Size(min=20,max=4000) String description,Long relatedOrderId,Long relatedSellerOrderId,Long relatedProductId,Long relatedInquiryId,Long relatedReferralId){}
 public record ReportResponse(Long id,String reportNumber,String reportedEntityType,String reportedEntityId,SafetyReportReason reasonCode,String description,SafetyReportStatus status,Instant createdAt,Instant reviewedAt,Instant resolvedAt){}
 public record AdminReportResponse(Long id,String reportNumber,Long reporterUserId,String reporterEmail,Long reportedUserId,String reportedUserEmail,String reportedEntityType,String reportedEntityId,SafetyReportReason reasonCode,String description,SafetyReportStatus status,Long caseId,String caseNumber,Instant createdAt){}
 public record SignalResponse(Long id,String signalType,RiskSeverity severity,String subjectEntityType,String subjectEntityId,String sourceEntityType,String sourceEntityId,String summary,String details,Instant createdAt){}
 public record CaseEventResponse(Long id,String eventType,Long actorUserId,String note,RiskCaseStatus oldStatus,RiskCaseStatus newStatus,Instant createdAt){}
 public record CaseLinkResponse(String entityType,String entityId){}
 public record CaseSummaryResponse(Long id,String caseNumber,RiskCaseStatus status,RiskSeverity severity,RiskDomain primaryDomain,Long subjectUserId,String subjectEmail,RoleName subjectRole,String subjectEntityType,String subjectEntityId,String summary,long signalCount,long reportCount,long uniqueReporterCount,Instant openedAt,Instant updatedAt){}
 public record CaseDetailResponse(CaseSummaryResponse riskCase,List<SignalResponse> signals,List<AdminReportResponse> reports,List<CaseEventResponse> events,List<CaseLinkResponse> links,String assignedAdminEmail,RiskResolutionCode resolutionCode,String resolutionNote){}
 public record DashboardSummary(long openCases,long highCriticalCases,long userReports,long paymentRefundRisk,long confirmedViolations,List<TrendPoint> trend){}
 public record TrendPoint(String date,long total,long highCritical,long userReports){}
 public record CaseActionRequest(@NotBlank @Size(min=5,max=2000) String note,RiskResolutionCode resolutionCode){}
}
