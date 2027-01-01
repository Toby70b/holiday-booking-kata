package com.harbourhill.holidays.domain;

/**
 * The statuses of an amendment
 */
public enum AmendmentStatus {
    /**
     * The initial status of an amendment when it is created
     */
    REQUESTED,

    /**
     * The amendment has been successfully sent to the hotel and awaits their final decision.
     */
    ON_REQUEST,

    /**
     * The amendment has been confirmed by the supplier. This is a final state and  amendment should no longer be modified
     */
    CONFIRMED,

    /**
     * The amendment has been declined. This is a final state and  amendment should no longer be modified
     */
    DECLINED
}
