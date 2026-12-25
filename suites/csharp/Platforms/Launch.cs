namespace RouteReady.E2E.Platforms;

/// <summary>How the app is opened.</summary>
/// <param name="Flow">A file in <c>shared/fixtures</c> with the steps to use in place of the bundled ones, as the server would send them.</param>
/// <param name="Config">A file in <c>shared/fixtures</c> with the limits, equipment and coefficients to use in place of the bundled ones.</param>
/// <param name="LargeText">Whether the courier has set the text of the device to an accessibility size.</param>
public sealed record Launch(string? Flow = null, string? Config = null, bool LargeText = false)
{
    public string? FlowJson => Fixture(Flow);

    public string? ConfigJson => Fixture(Config);

    private static string? Fixture(string? name) =>
        name is null ? null : File.ReadAllText(Path.Combine(Repository.Root, "shared", "fixtures", $"{name}.json"));
}
