using System.Runtime.CompilerServices;

namespace RouteReady.E2E.Platforms;

/// <summary>Finds the files that every language shares.</summary>
internal static class Repository
{
    /// <summary>The compiler knows where this file is, while the tests run from a folder deep in <c>bin</c>.</summary>
    public static string Root { get; } = Path.GetFullPath(Path.Combine(Path.GetDirectoryName(ThisFile())!, "..", "..", ".."));

    private static string ThisFile([CallerFilePath] string path = "") => path;
}
