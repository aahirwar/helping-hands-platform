package org.helpinghands.user.model;

import java.util.List;

public record UserSummary(
        UserProfile profile,
        Preferences preferences,
        Address address,
        List<KycDocument> kycDocuments,
        List<TrustSignal> trustSignals
) { }
