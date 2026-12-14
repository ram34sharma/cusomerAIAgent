package com.acme.supportagent.agent.confirmation;

public enum PendingActionStatus {
    PENDING,
    CONFIRMED,
    REJECTED,
    /** The user ignored the card and typed a new message instead. */
    SUPERSEDED
}
