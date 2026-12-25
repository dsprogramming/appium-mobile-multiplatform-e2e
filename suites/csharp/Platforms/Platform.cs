using System.Text.Json;
using OpenQA.Selenium;
using OpenQA.Selenium.Appium;

namespace RouteReady.E2E.Platforms;

/// <summary>Everything that differs between the two platforms; screens and scenarios know nothing about it.</summary>
public abstract class Platform
{
    /// <summary>The first session on a simulator builds WebDriverAgent, which takes minutes.</summary>
    protected static readonly TimeSpan LongestRequest = TimeSpan.FromMinutes(10);

    /// <summary>The platform of this run, which <c>scripts/run.sh</c> passes in the environment.</summary>
    public static Platform Current() => Environment.GetEnvironmentVariable("E2E_PLATFORM") == "android" ? new Android() : new Ios();

    public abstract string Name { get; }

    /// <summary>The only text field of the app has no identifier on either platform, so its type finds it.</summary>
    public abstract By TextField { get; }

    /// <summary>Installs the app on the device and opens it with no earlier answers.</summary>
    public virtual AppiumDriver Open(Launch launch)
    {
        var file = Path.Combine(Repository.Root, "build", $"session-{Name}.json");
        if (!File.Exists(file)) throw new InvalidOperationException($"No {file}: start the suite with ./e2e");
        using var session = JsonDocument.Parse(File.ReadAllText(file));
        var options = new AppiumOptions();
        foreach (var capability in session.RootElement.GetProperty("capabilities").EnumerateObject()) Add(options, capability);
        return Connect(new Uri(session.RootElement.GetProperty("url").GetString()!), options, launch);
    }

    /// <summary>Leaves the device as it was before <see cref="Open"/>.</summary>
    public virtual void Close(AppiumDriver driver) => driver.Quit();

    public virtual void Turn(AppiumDriver driver, ScreenOrientation orientation) => driver.Orientation = orientation;

    protected abstract AppiumDriver Connect(Uri server, AppiumOptions options, Launch launch);

    public abstract bool IsChosen(AppiumElement option);

    public abstract void FinishTyping(AppiumDriver driver);

    /// <summary>The client has a property for the common capabilities and refuses them under their names.</summary>
    private static void Add(AppiumOptions options, JsonProperty capability)
    {
        var value = capability.Value;
        switch (capability.Name)
        {
            case "platformName": options.PlatformName = value.GetString(); break;
            case "appium:automationName": options.AutomationName = value.GetString(); break;
            case "appium:app": options.App = value.GetString(); break;
            case "appium:deviceName": options.DeviceName = value.GetString(); break;
            case "appium:platformVersion": options.PlatformVersion = value.GetString(); break;
            default:
                options.AddAdditionalAppiumOption(capability.Name, value.ValueKind switch
                {
                    JsonValueKind.True or JsonValueKind.False => value.GetBoolean(),
                    JsonValueKind.Number => value.GetInt32(),
                    _ => value.GetString()!,
                });
                break;
        }
    }
}
