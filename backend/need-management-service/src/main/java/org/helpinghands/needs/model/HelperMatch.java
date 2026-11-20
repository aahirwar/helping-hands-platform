package org.helpinghands.needs.model;

import java.util.UUID;

public record HelperMatch(UUID helperId, String displayName, int score, String reason) { }
