package io.routeready.e2e.screens;

/** The screens of the app, each with the identifier its title carries on every platform. */
public enum Screen {
    WELCOME("welcome"),
    TRANSPORT_MODE("transportMode"),
    EQUIPMENT_READINESS("equipmentReadiness"),
    SERVICE_AREA("serviceArea"),
    WEEKLY_HOURS("weeklyHours"),
    CAPACITY_SUMMARY("capacitySummary"),
    SETUP_COMPLETE("setupComplete");

    final String identifier;

    Screen(String name) {
        identifier = "onboarding.screen." + name;
    }
}
