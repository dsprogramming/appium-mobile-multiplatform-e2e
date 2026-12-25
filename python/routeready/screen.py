from enum import Enum


class Screen(Enum):
    """The screens of the app, each with the identifier its title carries on both platforms."""

    WELCOME = "welcome"
    TRANSPORT_MODE = "transportMode"
    EQUIPMENT_READINESS = "equipmentReadiness"
    SERVICE_AREA = "serviceArea"
    WEEKLY_HOURS = "weeklyHours"
    CAPACITY_SUMMARY = "capacitySummary"
    SETUP_COMPLETE = "setupComplete"

    @property
    def identifier(self) -> str:
        return f"onboarding.screen.{self.value}"
