package com.momoassistant.demo;

/** Published when someone enters the demo account; {@code created} is true the first time (account just made). */
public record DemoAccountOpened(long userId, boolean created) {}
