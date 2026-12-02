package com.momoassistant.demo;

import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import com.momoassistant.common.config.AppProperties;

import lombok.RequiredArgsConstructor;

/** Loads the sample data when the demo account is opened (spec S1: "Vào tài khoản demo"). */
@Component
@RequiredArgsConstructor
public class DemoSeedListener {

    private final DemoDataSeeder seeder;
    private final AppProperties props;

    @EventListener
    public void onDemoAccountOpened(DemoAccountOpened e) {
        if (e.created() || props.demo().resetOnLogin()) {
            seeder.reseed(e.userId());
        }
    }
}
