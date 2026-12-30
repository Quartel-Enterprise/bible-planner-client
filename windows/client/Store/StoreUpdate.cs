namespace BiblePlanner.Client.Store;

public enum StoreUpdateCheck
{
    Available,
    UpToDate,
    Failed,
}

/// <summary>How the download of an update ended. Its install closes the app, so nothing is told of it.</summary>
public enum StoreUpdateDownload
{
    Downloaded,
    Declined,
    Failed,
}

/// <summary>What the app is doing about an update the person asked for.</summary>
public enum StoreUpdateStep
{
    None,
    Downloading,

    /// <summary>Downloaded, and waiting for a moment to close the app in.</summary>
    Waiting,
}

public static class StoreUpdate
{
    /// <summary>
    /// The version of an update as the app writes its own, or null when it isn't above the one running: Microsoft doesn't say
    /// whether the package it lists is the new one or the one installed.
    /// </summary>
    public static string? VersionOf(Version offered, Version installed) => offered > installed ? offered.ToString(3) : null;
}
