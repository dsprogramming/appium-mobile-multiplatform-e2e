using System.Text;
using OpenQA.Selenium;
using OpenQA.Selenium.Appium;
using OpenQA.Selenium.Appium.Android;

namespace RouteReady.E2E.Platforms;

internal sealed class Android : Platform
{
    private string? earlierFontScale;

    public override string Name => "android";

    public override By TextField => MobileBy.ClassName("android.widget.EditText");

    public override AppiumDriver Open(Launch launch)
    {
        var driver = base.Open(launch);
        // The size belongs to the device and not to the app, so it is put back in Close.
        if (launch.LargeText)
        {
            earlierFontScale = Settings(driver, "get", "system", "font_scale");
            Settings(driver, "put", "system", "font_scale", "2.0");
        }
        return driver;
    }

    public override void Close(AppiumDriver driver)
    {
        // A device on which nobody has changed the size has no value yet.
        if (earlierFontScale is not null) Settings(driver, "put", "system", "font_scale", earlierFontScale == "null" ? "1.0" : earlierFontScale);
        base.Close(driver);
    }

    private static string Settings(AppiumDriver driver, params string[] arguments) =>
        driver.ExecuteScript("mobile: shell", new Dictionary<string, object> { ["command"] = "settings", ["args"] = arguments })!.ToString()!.Trim();

    /// <summary>A debug build reads the configuration from the extras of its intent, in Base64.</summary>
    protected override AppiumDriver Connect(Uri server, AppiumOptions options, Launch launch)
    {
        var extras = new List<string>();
        if (launch.FlowJson is { } flow) extras.Add($"--es routeready.flow {Base64(flow)}");
        if (launch.ConfigJson is { } config) extras.Add($"--es routeready.config {Base64(config)}");
        options.AddAdditionalAppiumOption("appium:optionalIntentArguments", string.Join(' ', extras));
        return new AndroidDriver(server, options, LongestRequest);
    }

    private static string Base64(string text) => Convert.ToBase64String(Encoding.UTF8.GetBytes(text));

    /// <summary>One of several is a radio button, which is selected; one of many is a checkbox, which is checked.</summary>
    public override bool IsChosen(AppiumElement option) => option.GetAttribute("selected") == "true" || option.GetAttribute("checked") == "true";

    public override void FinishTyping(AppiumDriver driver) => driver.HideKeyboard();
}
