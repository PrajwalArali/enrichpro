package com.example.enrichpro.util;

import com.example.enrichpro.EnrichProApplication;
import com.example.enrichpro.service.ProviderKeyService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.boot.WebApplicationType;

@Slf4j
public class ResetProviderKeysApp {

    public static void main(String[] args) {
        log.info("Starting ResetProviderKeysApp (non-web)");

        ConfigurableApplicationContext ctx = new SpringApplicationBuilder(EnrichProApplication.class)
                .web(WebApplicationType.NONE)
                .run(args);

        try {
            ProviderKeyService svc = ctx.getBean(ProviderKeyService.class);

            log.info("Invoking resetAllKeysToActive()");
            svc.resetAllKeysToActive();
            log.info("resetAllKeysToActive completed successfully");

        }    catch (Exception e) {
            log.error("Error while resetting provider keys", e);
            System.exit(1);
        } finally {
            ctx.close();
        }

        System.exit(0);
    }
}
