using NUnit.Framework;
using OpenQA.Selenium;
using RouteReady.E2E.Screens;
using static RouteReady.E2E.Scenarios.Bundled;

namespace RouteReady.E2E.Scenarios;

/// <summary>What survives when a courier goes back, starts over or turns the device.</summary>
public sealed class KeptAnswersTests : CourierScenario
{
    [Test]
    public void GoingBackKeepsAnEarlierAnswer()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Scooter);
        App.Expect(Screen.EquipmentReadiness);

        App.GoBack();

        App.Expect(Screen.TransportMode);
        App.ExpectContinueAvailable();
    }

    [Test]
    public void StartingOverKeepsEarlierAnswersForReview()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);
        App.EnterWeeklyHours("20");

        // Unlike planning another week, which discards the plan, starting over revisits it from the top.
        App.StartOver();
        App.StartPlanning();

        App.Expect(Screen.TransportMode);
        App.ExpectContinueAvailable();
    }

    [Test]
    public void TurningTheDeviceKeepsTheStepAndItsAnswer()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);
        App.TypeWeeklyHours("20");

        App.TurnTheDevice(ScreenOrientation.Landscape);
        App.ExpectEnteredHours("20");
        App.TurnTheDevice(ScreenOrientation.Portrait);
        App.ExpectEnteredHours("20");

        App.ContinueToNextStep();
        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(48);
    }
}
