using OpenQA.Selenium;
using OpenQA.Selenium.Appium;
using OpenQA.Selenium.Appium.iOS;

namespace RouteReady.E2E.Platforms;

internal sealed class Ios : Platform
{
    public override string Name => "ios";

    public override By TextField => MobileBy.ClassName("XCUIElementTypeTextField");

    /// <summary>A debug build reads the configuration and the animation switch from its environment.</summary>
    protected override AppiumDriver Connect(Uri server, AppiumOptions options, Launch launch)
    {
        var environment = new Dictionary<string, object> { ["ROUTEREADY_ANIMATIONS"] = "off" };
        if (launch.FlowJson is { } flow) environment["ROUTEREADY_RESOURCE_FLOW"] = flow;
        if (launch.ConfigJson is { } config) environment["ROUTEREADY_RESOURCE_CONFIG"] = config;
        string[] textSize = ["-UIPreferredContentSizeCategoryName", "UICTContentSizeCategoryAccessibilityXL"];
        options.AddAdditionalAppiumOption("appium:processArguments", new Dictionary<string, object>
        {
            ["args"] = launch.LargeText ? textSize : [],
            ["env"] = environment,
        });
        return new IOSDriver(server, options, LongestRequest);
    }

    public override bool IsChosen(AppiumElement option) => option.Selected;

    /// <summary>An iPhone keeps the app upright and reports that as an error, while an iPad turns it.</summary>
    public override void Turn(AppiumDriver driver, ScreenOrientation orientation)
    {
        try
        {
            base.Turn(driver, orientation);
        }
        catch (WebDriverException error) when (error.Message.Contains("Unable To Rotate Device"))
        {
        }
    }

    /// <summary>The action stays above the keyboard, so there is nothing to hide.</summary>
    public override void FinishTyping(AppiumDriver driver)
    {
    }
}
