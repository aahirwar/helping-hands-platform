# Domain Events

These events form the first integration contract between services.

| Event | Producer | Consumers | Meaning |
| --- | --- | --- | --- |
| UserRegistered | User Service | Verification, Notification | A new platform user was created. |
| NeedSubmitted | Need Management | Verification, Notification | A beneficiary submitted a request. |
| NeedVerified | Verification | Matching, Trust & Fraud | A need passed required verification checks. |
| NeedRejected | Verification | Notification, Impact | A need failed verification or requires manual review. |
| MatchGenerated | Matching Engine | Notification, Impact | Helper candidates were ranked for a need. |
| HelperCommitted | Fulfillment | Notification, Need Management | A helper committed resources, time, or payment. |
| HelpDelivered | Fulfillment | Impact, Notification | Delivery proof has been submitted. |
| BeneficiaryConfirmed | Fulfillment | Impact, Trust & Fraud | Beneficiary confirmed completion. |
| CaseClosed | Fulfillment | Impact, User Service | Request lifecycle completed. |
| FraudSignalRaised | Trust & Fraud | Verification, Admin Console | A suspicious pattern requires review. |

