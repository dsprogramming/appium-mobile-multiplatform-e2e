using NUnit.Framework;
using RouteReady.E2E.Platforms;
using RouteReady.E2E.Screens;
using static RouteReady.E2E.Scenarios.Bundled;

namespace RouteReady.E2E.Scenarios;

/// <summary>What a configuration from the server may change. Each one is a file in <c>shared/fixtures</c>.</summary>
public sealed class ConfigurationTests : CourierScenario
{
    private const int NarrowEquipment = 1;
    private const int LongestEquipment = 5;

    [Test]
    public void AConfigurationCanReorderTheMiddleSteps()
    {
        App.Open(new Launch(Flow: "flow-area-first"));
        App.StartPlanning();

        App.ChooseServiceArea(CityCenter);
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.EnterWeeklyHours("20");

        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(48);
    }

    [Test]
    public void ConfiguredLimitsApplyToWeeklyHours()
    {
        App.Open(new Launch(Config: "config-narrow-hours"));
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(NarrowEquipment);
        App.ChooseServiceArea(CityCenter);

        App.EnterWeeklyHours("20");
        App.ExpectEnteredHours("20");

        // 10 hours × 2 stops an hour, with every multiplier at 1 in this configuration.
        App.EnterWeeklyHours("10");
        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(20);
    }

    /// <summary>On its own the second file would reject 20 hours, so accepting them proves that the broken flow took it down too.</summary>
    [Test]
    public void AnUnsupportedFlowDiscardsTheWholeConfiguration()
    {
        App.Open(new Launch(Flow: "flow-unsupported-version", Config: "config-narrow-hours"));
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);
        App.EnterWeeklyHours("20");

        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(48);
    }

    [Test]
    public void ALongListScrollsUnderAPinnedContinue()
    {
        App.Open(new Launch(Config: "config-long-list"));
        App.StartPlanning();
        App.ChooseTransport(Bicycle);

        App.Expect(Screen.EquipmentReadiness);
        App.ExpectEveryOptionCanBeScrolledTo(LongestEquipment);
        App.ExpectContinueUnavailable("no item is confirmed yet");

        App.ConfirmEquipment(LongestEquipment);
        App.Expect(Screen.ServiceArea);
    }
}
