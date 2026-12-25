using NUnit.Framework;
using RouteReady.E2E.Screens;
using static RouteReady.E2E.Scenarios.Bundled;

namespace RouteReady.E2E.Scenarios;

/// <summary>What each step asks for before it lets the courier continue.</summary>
public sealed class StepRulesTests : CourierScenario
{
    [Test]
    public void TransportWithholdsContinueUntilSomethingIsSelected()
    {
        App.Open();
        App.StartPlanning();

        App.Expect(Screen.TransportMode);
        App.ExpectContinueUnavailable("no transport is selected yet");

        App.TapOption(Bicycle);
        App.ExpectContinueAvailable();
    }

    [Test]
    public void ServiceAreaWithholdsContinueUntilSomethingIsSelected()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);

        App.Expect(Screen.ServiceArea);
        App.ExpectContinueUnavailable("no area is selected yet");

        App.TapOption(CityCenter);
        App.ExpectContinueAvailable();
    }

    [Test]
    public void EquipmentWithholdsContinueUntilEveryItemIsConfirmed()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);

        App.Expect(Screen.EquipmentReadiness);
        for (var item = 0; item < BicycleEquipment; item++)
        {
            App.ExpectContinueUnavailable($"{item} of {BicycleEquipment} items are confirmed");
            App.TapOption(item);
        }
        App.ExpectContinueAvailable();
    }

    [Test]
    public void ChangingTransportClearsEquipmentReadiness()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.Expect(Screen.EquipmentReadiness);
        for (var item = 0; item < BicycleEquipment; item++)
        {
            App.TapOption(item);
        }
        App.ExpectContinueAvailable();

        App.ChangeTransport();
        App.ChooseTransport(Car);

        App.Expect(Screen.EquipmentReadiness);
        App.ExpectContinueUnavailable("another transport needs its own equipment confirmed");
    }

    [Test]
    public void HoursBelowTheMinimumKeepTheCourierOnTheStep()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);

        App.EnterWeeklyHours("2");
        App.ExpectEnteredHours("2");

        // An accepted value proves that the step refused the first one and not every one.
        App.EnterWeeklyHours("20");
        App.Expect(Screen.CapacitySummary);
    }

    [Test]
    public void HoursAboveTheMaximumAreRejectedAndFractionsAccepted()
    {
        App.Open();
        App.StartPlanning();
        App.ChooseTransport(Bicycle);
        App.ConfirmEquipment(BicycleEquipment);
        App.ChooseServiceArea(CityCenter);

        App.EnterWeeklyHours("61");
        App.ExpectEnteredHours("61");

        // 12.5 hours × 2.4 × 0.85 × 1.2 = 30.6, rounded down once.
        App.EnterWeeklyHours("12.5");
        App.Expect(Screen.CapacitySummary);
        App.ExpectEstimatedStops(30);
    }
}
