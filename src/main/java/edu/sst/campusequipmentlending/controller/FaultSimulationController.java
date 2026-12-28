package edu.sst.campusequipmentlending.controller;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Opt-in endpoint that throws an unexpected exception so the {@code catchAll} handler's safe 500
 * response can be checked manually (Postman / REST client). Disabled by default; enable with
 * {@code APP_SIMULATE_ERRORS=true} (property {@code app.diagnostics.simulate-errors}).
 * When disabled the route does not exist and returns 404.
 */
@RestController
@RequestMapping("/api/diagnostics")
@ConditionalOnProperty(name = "app.diagnostics.simulate-errors", havingValue = "true")
public class FaultSimulationController {

    @GetMapping("/unexpected-error")
    public void unexpectedError() {
        throw new IllegalStateException("Simulated unexpected failure (secret detail that must not leak)");
    }
}
