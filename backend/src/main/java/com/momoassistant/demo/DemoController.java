package com.momoassistant.demo;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.momoassistant.common.security.CurrentUser;
import com.momoassistant.demo.TimeTravelService.Result;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/demo")
@RequiredArgsConstructor
public class DemoController {

    private final TimeTravelService timeTravel;
    private final DemoDataSeeder seeder;

    public record TimeTravelRequest(@Min(1) @Max(TimeTravelService.MAX_DAYS) int days) {}

    @PostMapping("/time-travel")
    public Result travel(@Valid @RequestBody TimeTravelRequest req) {
        return timeTravel.travel(CurrentUser.id(), req.days());
    }

    /** Wipes the demo account and loads the sample persona again. Only for the demo account. */
    @PostMapping("/reset")
    public Result reloadSampleData() {
        return seeder.reseed(CurrentUser.id());
    }

    @PostMapping("/time-travel/reset")
    public Result reset() {
        return timeTravel.reset(CurrentUser.id());
    }
}
