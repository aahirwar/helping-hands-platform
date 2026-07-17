package org.helpinghands.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

enum Role { HELPER, BENEFICIARY, VERIFIER, ORGANIZATION, ADMIN }
enum OnboardingStatus { REGISTERED, PROFILE_COMPLETED, KYC_PENDING, ACTIVE, SUSPENDED }
enum KycStatus { NOT_STARTED, IN_REVIEW, APPROVED, REJECTED }
enum KycDocumentType { AADHAAR, MOBILE, EMAIL, MEDICAL_RECORD, INCOME_PROOF, SCHOOL_RECORD, LEGAL_RECORD, ORGANIZATION_PROOF, OTHER }
enum SessionChannel { SMS, WHATSAPP, EMAIL, PUSH }
enum AdminAction { APPROVE, REJECT, SUSPEND, REINSTATE, REQUEST_MORE_INFO }

record CreateUserRequest(
        @NotNull Role role,
        @NotBlank String displayName,
        @NotBlank String phone,
        @Email String email,
        @NotBlank String locality,
        List<String> helpAreas,
        PreferencesRequest preferences,
        AddressRequest address
) { }

record UpdateProfileRequest(
        @NotBlank String displayName,
        @Email String email,
        @NotBlank String locality,
        List<String> helpAreas
) { }

record UpdateRoleRequest(@NotNull Role role) { }

record PreferencesRequest(
        String preferredLanguage,
        List<String> notificationChannels,
        boolean consentShareProfile,
        boolean consentContact,
        boolean consentDataProcessing
) { }

record AddressRequest(
        @NotBlank String line1,
        String line2,
        @NotBlank String city,
        @NotBlank String state,
        @NotBlank String postalCode,
        String country,
        Double latitude,
        Double longitude,
        @Min(1) @Max(500) Integer serviceRadiusKm
) { }

record SubmitKycDocumentRequest(
        @NotNull KycDocumentType documentType,
        @NotBlank String documentUri
) { }

record ReviewKycRequest(
        @NotNull KycStatus status,
        UUID reviewerId,
        String notes
) { }

record TrustSignalRequest(
        @NotBlank String signalType,
        @Min(-100) @Max(100) int scoreDelta,
        @NotBlank String source,
        String notes
) { }

record CreateSessionRequest(
        @NotNull UUID userId,
        @NotNull SessionChannel channel,
        @NotBlank String subject
) { }

record VerifySessionRequest(boolean otpVerified) { }

record AdminReviewRequest(
        UUID adminId,
        @NotNull AdminAction action,
        String notes
) { }

record UserProfile(
        UUID id,
        Role role,
        String displayName,
        String phone,
        String email,
        String locality,
        List<String> helpAreas,
        int trustScore,
        OnboardingStatus onboardingStatus,
        KycStatus kycStatus,
        Instant createdAt,
        Instant updatedAt
) { }

record UserSummary(
        UserProfile profile,
        Preferences preferences,
        Address address,
        List<KycDocument> kycDocuments,
        List<TrustSignal> trustSignals
) { }

record Preferences(
        UUID userId,
        String preferredLanguage,
        List<String> notificationChannels,
        boolean consentShareProfile,
        boolean consentContact,
        boolean consentDataProcessing,
        Instant updatedAt
) { }

record Address(
        UUID userId,
        String line1,
        String line2,
        String city,
        String state,
        String postalCode,
        String country,
        Double latitude,
        Double longitude,
        Integer serviceRadiusKm,
        Instant updatedAt
) { }

record KycDocument(
        UUID id,
        UUID userId,
        KycDocumentType documentType,
        String documentUri,
        KycStatus status,
        UUID reviewerId,
        String notes,
        Instant submittedAt,
        Instant reviewedAt
) { }

record TrustSignal(
        UUID id,
        UUID userId,
        String signalType,
        int scoreDelta,
        String source,
        String notes,
        Instant createdAt
) { }

record ActivityLog(
        UUID id,
        UUID userId,
        UUID actorId,
        String action,
        String details,
        Instant createdAt
) { }

record DomainEvent(
        UUID id,
        UUID aggregateId,
        String eventType,
        String payload,
        boolean published,
        Instant createdAt
) { }

record UserSession(
        UUID id,
        UUID userId,
        SessionChannel channel,
        String subject,
        boolean otpVerified,
        Instant expiresAt,
        Instant createdAt
) { }

record AdminReviewAction(
        UUID id,
        UUID targetUserId,
        UUID adminId,
        AdminAction action,
        String notes,
        Instant createdAt
) { }
