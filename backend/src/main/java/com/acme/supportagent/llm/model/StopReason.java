package com.acme.supportagent.llm.model;

/** Why the model stopped - normalized across providers. */
public enum StopReason {
    /** The model finished its answer. */
    END_TURN,
    /** The model wants one or more tools executed before it continues. */
    TOOL_USE,
    /** The answer was cut off by the output-token limit. */
    MAX_TOKENS,
    /** The provider's safety system declined the request. */
    REFUSAL,
    /** Anything else (unknown / future values). */
    OTHER
}
