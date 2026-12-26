using System.Drawing;
using OpenQA.Selenium;
using OpenQA.Selenium.Appium;
using OpenQA.Selenium.Appium.Service;

namespace RouteReady.E2E.Platforms;

internal sealed class Web : Platform
{
    public override string Name => "web";

    public override By TextField => By.CssSelector("input[type=text]");

    /// <summary>The server of the page sends the configuration that its address names, as <c>shared/server/site.mjs</c> says.</summary>
    protected override AppiumDriver Connect(Uri server, AppiumOptions options, Launch launch)
    {
        using var session = Session();
        var arguments = session.RootElement.GetProperty("capabilities").GetProperty("goog:chromeOptions").GetProperty("args");
        options.AddAdditionalAppiumOption("goog:chromeOptions", new Dictionary<string, object>
        {
            ["args"] = arguments.EnumerateArray().Select(argument => argument.GetString()!).ToArray(),
            // The size of the text is a setting of the browser, which is 16 pixels until a person changes it.
            ["prefs"] = new Dictionary<string, object> { ["webkit.webprefs.default_font_size"] = launch.LargeText ? 32 : 16 },
        });
        var driver = new ChromiumDriver(server, options, LongestRequest);
        driver.Navigate().GoToUrl($"{session.RootElement.GetProperty("page").GetString()}/{launch.Flow ?? "bundled"}/{launch.Config ?? "bundled"}/");
        return driver;
    }

    public override By ByIdentifier(string identifier) => By.CssSelector($"[data-testid=\"{identifier}\"]");

    public override string EnteredText(AppiumElement field) => field.GetDomProperty("value") ?? "";

    /// <summary>An option is a label around the radio button or the checkbox that holds the state.</summary>
    public override bool IsChosen(AppiumElement option) => option.FindElement(By.TagName("input")).Selected;

    /// <summary>A window has no orientation, so its width and height change places.</summary>
    public override void Turn(AppiumDriver driver, ScreenOrientation orientation)
    {
        var window = driver.Manage().Window;
        var shorter = Math.Min(window.Size.Width, window.Size.Height);
        var longer = Math.Max(window.Size.Width, window.Size.Height);
        window.Size = orientation == ScreenOrientation.Landscape ? new Size(longer, shorter) : new Size(shorter, longer);
    }

    /// <summary>The client has a class for each mobile platform and none for a browser.</summary>
    private sealed class ChromiumDriver(Uri server, AppiumOptions options, TimeSpan timeout) : AppiumDriver(server, options.ToCapabilities(), timeout, AppiumClientConfig.DefaultConfig());

    /// <summary>A computer has no keyboard on the screen, so there is nothing to hide.</summary>
    public override void FinishTyping(AppiumDriver driver)
    {
    }
}
