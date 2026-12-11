namespace Scydebox.DemoHost;

internal static partial class Log
{
    [LoggerMessage(Level = LogLevel.Warning, Message = "SCYDEBOX DemoHost: DEV ONLY, no TLS, no authentication. Listening on {Urls}")]
    public static partial void DevOnly(ILogger logger, string urls);

    [LoggerMessage(Level = LogLevel.Debug, Message = "Connection ended")]
    public static partial void ConnectionEnded(ILogger logger, Exception exception);
}
