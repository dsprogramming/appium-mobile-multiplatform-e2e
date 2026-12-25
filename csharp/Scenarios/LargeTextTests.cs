using NUnit.Framework;
using RouteReady.E2E.Platforms;
using RouteReady.E2E.Screens;
using static RouteReady.E2E.Scenarios.Bundled;

namespace RouteReady.E2E.Scenarios;

public sealed class LargeTextTests : CourierScenario
{
    [Test]
    public void EveryStepStaysUsableWithLargeText()
    {
        App.Open(new Launch(LargeText: true));
        App.ExpectContinueWithinReach();
        App.StartPlanning();

        App.Expect(Screen.TransportMode);
        App.ExpectEveryOptionCanBeScrolledTo(Transports);
        App.ChooseTransport(Bicycle);

        App.Expect(Screen.EquipmentReadiness);
        App.ExpectEveryOptionCanBeScrolledTo(BicycleEquipment);
        App.ConfirmEquipment(BicycleEquipment);

        App.Expect(Screen.ServiceArea);
        App.ExpectEveryOptionCanBeScrolledTo(Areas);
        App.ChooseServiceArea(CityCenter);

        App.Expect(Screen.WeeklyHours);
        App.ExpectContinueWithinReach();
        App.EnterWeeklyHours("20");

        App.Expect(Screen.CapacitySummary);
        App.ExpectContinueWithinReach();
        App.FinishSetup();

        App.Expect(Screen.SetupComplete);
        App.ExpectContinueWithinReach();
    }
}
