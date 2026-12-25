using NUnit.Framework;
using RouteReady.E2E.Screens;
using static RouteReady.E2E.Scenarios.Bundled;

namespace RouteReady.E2E.Scenarios;

public sealed class CompletePlanTests : CourierScenario
{
    [Test]
    public void ACourierCompletesAPlanFromWelcomeToTheEnd()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);
        App.EnterWeeklyHours("20");

        // 20 hours × 2.4 stops an hour × 0.85 for a bicycle × 1.2 in the city center = 48.96, rounded down once.
        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(48);

        App.FinishSetup();
        App.Expect(Screen.SetupComplete);
        App.ExpectEstimatedStops(48);
        App.ExpectNoWayBackToThePlan();
    }

    [Test]
    public void PlanningAnotherWeekStartsWithNoAnswers()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Car);
        App.ConfirmEquipment(CarEquipment);
        App.ChooseServiceArea(Residential);
        App.EnterWeeklyHours("20");
        App.FinishSetup();

        App.PlanAnotherWeek();
        App.StartPlanning();

        App.Expect(Screen.TransportMode);
        App.ExpectContinueUnavailable("a new plan must not inherit the previous transport");
    }
}
