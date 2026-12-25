using NUnit.Framework;
using NUnit.Framework.Interfaces;
using RouteReady.E2E.Platforms;
using RouteReady.E2E.Screens;

namespace RouteReady.E2E.Scenarios;

/// <summary>Gives a scenario the app, which it opens when it has said how, and closes the app afterwards.</summary>
public abstract class CourierScenario
{
    private Platform platform = null!;

    protected CourierApp App { get; private set; } = null!;

    [SetUp]
    public void PrepareApp()
    {
        platform = Platform.Current();
        App = new CourierApp(platform);
    }

    [TearDown]
    public void CloseApp()
    {
        try
        {
            if (TestContext.CurrentContext.Result.Outcome.Status == TestStatus.Failed) KeepLastScreen();
        }
        finally
        {
            App.Close();
        }
    }

    /// <summary>A failed scenario leaves the last screen and its element tree in <c>build/failures</c>.</summary>
    private void KeepLastScreen()
    {
        if (App.OpenDriver is not { } driver) return;
        var folder = Directory.CreateDirectory(Path.Combine(Repository.Root, "build", "failures")).FullName;
        var name = $"csharp-{platform.Name}-{TestContext.CurrentContext.Test.MethodName}";
        driver.GetScreenshot().SaveAsFile(Path.Combine(folder, $"{name}.png"));
        File.WriteAllText(Path.Combine(folder, $"{name}.xml"), driver.PageSource);
    }
}
