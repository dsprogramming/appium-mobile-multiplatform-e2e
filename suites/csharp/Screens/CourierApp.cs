using NUnit.Framework;
using OpenQA.Selenium;
using OpenQA.Selenium.Appium;
using OpenQA.Selenium.Interactions;
using OpenQA.Selenium.Support.UI;
using RouteReady.E2E.Platforms;
using Platform = RouteReady.E2E.Platforms.Platform;

namespace RouteReady.E2E.Screens;

/// <summary>
/// What a courier can do in the app and see on the screen.
/// Every element is found by an identifier that all platforms share, so this class is the same for each of them.
/// </summary>
public sealed class CourierApp(Platform platform)
{
    private const int MostSwipes = 12;
    private const int MostTries = 3;
    private static readonly TimeSpan Patience = TimeSpan.FromSeconds(60);
    private static readonly TimeSpan Reaction = TimeSpan.FromSeconds(3);

    private readonly By primaryAction = platform.ByIdentifier("onboarding.primaryAction");
    private readonly By secondaryAction = platform.ByIdentifier("onboarding.secondaryAction");
    private readonly By estimate = platform.ByIdentifier("onboarding.capacityEstimate");
    private Screen? previous;

    /// <summary>Null until the scenario has opened the app.</summary>
    public AppiumDriver? OpenDriver { get; private set; }

    private AppiumDriver Driver => OpenDriver ?? throw new InvalidOperationException("The scenario has not opened the app yet");

    // What a courier does.

    public void Open(Launch? launch = null)
    {
        OpenDriver = platform.Open(launch ?? new Launch());
        Expect(Screen.Welcome);
    }

    public void Close()
    {
        if (OpenDriver is not null) platform.Close(OpenDriver);
    }

    public void StartPlanning()
    {
        Expect(Screen.Welcome);
        TapPrimaryAction();
    }

    public void ChooseTransport(int index)
    {
        Expect(Screen.TransportMode);
        TapOption(index);
        TapPrimaryAction();
    }

    public void ConfirmEquipment(int items)
    {
        Expect(Screen.EquipmentReadiness);
        for (var index = 0; index < items; index++) TapOption(index);
        TapPrimaryAction();
    }

    public void ChangeTransport()
    {
        Expect(Screen.EquipmentReadiness);
        Driver.FindElement(secondaryAction).Click();
    }

    public void ChooseServiceArea(int index)
    {
        Expect(Screen.ServiceArea);
        TapOption(index);
        TapPrimaryAction();
    }

    /// <summary>Replaces what the field already holds, and continues.</summary>
    public void EnterWeeklyHours(string hours)
    {
        TypeWeeklyHours(hours);
        TapPrimaryAction();
    }

    public void TypeWeeklyHours(string hours)
    {
        Expect(Screen.WeeklyHours);
        for (var attempt = 1; attempt <= MostTries; attempt++)
        {
            var field = Driver.FindElement(platform.TextField);
            field.Click();
            field.Clear();
            field.SendKeys(hours);
            if (Happens(() => EnteredHours() == hours, Reaction))
            {
                platform.FinishTyping(Driver);
                return;
            }
            // Text typed right after the field was cleared was seen to join the old one, so it is typed again, and the run says so.
            TestContext.Progress.WriteLine($"Attempt {attempt} to type {hours} left {EnteredHours()} in the field");
        }
        Assert.Fail($"The field does not take {hours}");
    }

    public void ContinueToNextStep() => TapPrimaryAction();

    public void FinishSetup()
    {
        Expect(Screen.CapacitySummary);
        TapPrimaryAction();
    }

    public void StartOver()
    {
        Expect(Screen.CapacitySummary);
        Driver.FindElement(secondaryAction).Click();
    }

    public void PlanAnotherWeek()
    {
        Expect(Screen.SetupComplete);
        TapPrimaryAction();
    }

    /// <summary>The Back button of the navigation bar on iOS, the system Back on Android, and Back of the browser on the web.</summary>
    public void GoBack() => Driver.Navigate().Back();

    /// <summary>An iPhone keeps the app upright, while an Android phone and a browser rearrange the screen.</summary>
    public void TurnTheDevice(ScreenOrientation orientation) => platform.Turn(Driver, orientation);

    /// <summary>Selects or confirms one option without leaving the step.</summary>
    public void TapOption(int index)
    {
        ScrollToOption(index);
        for (var tap = 1; tap <= MostTries; tap++)
        {
            Driver.FindElement(Option(index)).Click();
            if (Happens(() => platform.IsChosen(Driver.FindElement(Option(index))), Reaction)) return;
            // A tap right after a screen opened was seen to get lost, so it is repeated, and the run says so.
            TestContext.Progress.WriteLine($"Tap {tap} on option {index} of {previous} chose nothing");
        }
        Assert.Fail($"Option {index} of {previous} cannot be chosen");
    }

    // What a courier should see.

    /// <summary>
    /// Waits until this screen is the only one, because two screens share identifiers while one replaces the other.
    /// A screen that is already open is not looked for again: its title may have been scrolled away.
    /// </summary>
    public void Expect(Screen screen)
    {
        if (screen == previous) return;
        WaitUntil($"the {screen} screen is open", () => IsVisible(Title(screen)));
        if (previous is { } left) WaitUntil($"the {left} screen is gone", () => !IsVisible(Title(left)));
        previous = screen;
    }

    public void ExpectContinueAvailable() => WaitUntil($"Continue is available on {previous}", CanContinue);

    public void ExpectContinueUnavailable(string reason) =>
        Assert.That(CanContinue(), Is.False, $"Continue should not be available: {reason}");

    /// <summary>The summary and the completion screen both show an estimate, for example "48 stops", so it is read only when one is left.</summary>
    public void ExpectEstimatedStops(int stops)
    {
        WaitUntil("there is one estimate", () => Driver.FindElements(estimate).Count == 1);
        var shown = Driver.FindElement(estimate).Text;
        Assert.That(int.Parse(shown.Split()[0]), Is.EqualTo(stops), $"The estimate on {previous}");
    }

    public void ExpectEnteredHours(string hours)
    {
        Expect(Screen.WeeklyHours);
        WaitUntil($"the field holds {hours}", () => EnteredHours() == hours);
    }

    /// <summary>Goes through the whole list and back, so neither end can be out of reach, with Continue staying where it is.</summary>
    public void ExpectEveryOptionCanBeScrolledTo(int options)
    {
        foreach (var index in Enumerable.Range(0, options).Append(0))
        {
            ScrollToOption(index);
            ExpectContinueWithinReach();
        }
    }

    public void ExpectContinueWithinReach() => Assert.That(IsVisible(primaryAction), $"Continue is out of reach on {previous}");

    /// <summary>Going back from the finished plan leaves it finished on iOS and the web and leaves the app on Android, and never reopens the flow.</summary>
    public void ExpectNoWayBackToThePlan()
    {
        GoBack();
        var reopened = Happens(() => IsVisible(Title(Screen.CapacitySummary)), Reaction);
        Assert.That(reopened, Is.False, "Back reopened the plan after it was finished");
    }

    // How it is done.

    private string EnteredHours() => platform.EnteredText(Driver.FindElement(platform.TextField));

    private bool CanContinue() => Driver.FindElement(primaryAction).Enabled;

    private void TapPrimaryAction()
    {
        ExpectContinueAvailable();
        Driver.FindElement(primaryAction).Click();
    }

    /// <summary>Swipes towards the option until its middle is above the action, which stays at the bottom while the list scrolls.</summary>
    private void ScrollToOption(int index)
    {
        for (var swipe = 0; swipe <= MostSwipes; swipe++)
        {
            if (IsWithinReach(Option(index))) return;
            var isAbove = index == 0 || IsWithinReach(Option(index + 1));
            Swipe(isAbove ? 0.4 : 0.6, isAbove ? 0.6 : 0.4);
        }
        Assert.Fail($"Option {index} of {previous} cannot be scrolled into view");
    }

    private bool IsWithinReach(By option)
    {
        var bottom = Driver.FindElement(primaryAction).Location.Y;
        return Driver.FindElements(option).Where(element => element.Displayed).Any(element => element.Location.Y + element.Size.Height / 2 < bottom);
    }

    /// <summary>Drags one finger between two heights, given as shares of the window, and holds it at the end so the list does not glide on.</summary>
    private void Swipe(double from, double to)
    {
        var window = Driver.Manage().Window.Size;
        var x = window.Width / 2;
        var finger = new PointerInputDevice(PointerKind.Touch, "finger");
        var drag = new ActionSequence(finger);
        drag.AddAction(finger.CreatePointerMove(CoordinateOrigin.Viewport, x, (int)(window.Height * from), TimeSpan.Zero));
        drag.AddAction(finger.CreatePointerDown(MouseButton.Left));
        drag.AddAction(finger.CreatePointerMove(CoordinateOrigin.Viewport, x, (int)(window.Height * to), TimeSpan.FromMilliseconds(400)));
        drag.AddAction(finger.CreatePause(TimeSpan.FromMilliseconds(200)));
        drag.AddAction(finger.CreatePointerUp(MouseButton.Left));
        Driver.PerformActions([drag]);
    }

    private By Title(Screen screen)
    {
        var name = screen.ToString();
        return platform.ByIdentifier($"onboarding.screen.{char.ToLowerInvariant(name[0])}{name[1..]}");
    }

    private By Option(int index) => platform.ByIdentifier($"onboarding.option.{index}");

    private bool IsVisible(By locator) => Driver.FindElements(locator).Any(element => element.Displayed);

    private void WaitUntil(string what, Func<bool> condition) =>
        Assert.That(Happens(condition, Patience), $"Waited {Patience.TotalSeconds} s until {what}");

    private bool Happens(Func<bool> condition, TimeSpan timeout)
    {
        var wait = new DefaultWait<AppiumDriver>(Driver) { Timeout = timeout, PollingInterval = TimeSpan.FromMilliseconds(200) };
        // The screen may be redrawn between finding an element and asking about it.
        wait.IgnoreExceptionTypes(typeof(StaleElementReferenceException));
        try
        {
            return wait.Until(_ => condition());
        }
        catch (WebDriverTimeoutException)
        {
            return false;
        }
    }
}
