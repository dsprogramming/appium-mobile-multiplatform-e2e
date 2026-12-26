package io.routeready.e2e.screens

/** The screens of the app, each with the identifier its title carries on every platform. */
enum class Screen(name: String) {
    WELCOME("welcome"),
    TRANSPORT_MODE("transportMode"),
    EQUIPMENT_READINESS("equipmentReadiness"),
    SERVICE_AREA("serviceArea"),
    WEEKLY_HOURS("weeklyHours"),
    CAPACITY_SUMMARY("capacitySummary"),
    SETUP_COMPLETE("setupComplete");

    val identifier = "onboarding.screen.$name"
}
