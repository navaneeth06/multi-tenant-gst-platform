package com.navaneeth.multitenantgstplatform.infrastructure.seeder;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SeederRunner implements ApplicationRunner {

    private final AuthorizationSeeder authorizationSeeder;
    private final StateSeeder stateSeeder;
    private final DemoSeeder demoSeeder;

    @Override
    public void run(ApplicationArguments args) {

        authorizationSeeder.seed();

        if (!args.containsOption("seed")) {
            return;
        }

        List<String> seeds = args.getOptionValues("seed");

        if (seeds.contains("states")) {
            stateSeeder.seed();
        }

        if (seeds.contains("demo")) {
            demoSeeder.seed();
        }
    }
}