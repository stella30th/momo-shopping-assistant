package com.momoassistant.inventory.domain;

public enum CycleSource {
    /** Estimated from category defaults (first purchase). */
    DEFAULT,
    /** Personalized from the user's repeat purchases. */
    LEARNED
}
