using System.Buffers;
using System.Net.WebSockets;
using Google.Protobuf;
using Scydebox.Core.Demo;
using Scydebox.Core.Protocol;
using Scydebox.Protocol.V1;

namespace Scydebox.DemoHost;

public static class DemoHostApp
{
    public const int Port = 47800;
    public const string WebSocketPath = "/v1/ws";

    public static WebApplication Build(string[] args)
    {
        var builder = WebApplication.CreateSlimBuilder(args);
        if (string.IsNullOrEmpty(builder.Configuration["urls"]) && string.IsNullOrEmpty(Environment.GetEnvironmentVariable("ASPNETCORE_URLS")))
        {
            builder.WebHost.UseUrls($"http://0.0.0.0:{Port}");
        }

        builder.Services.AddSingleton(TimeProvider.System);
        var app = builder.Build();
        Map(app);
        return app;
    }

    public static void Map(WebApplication app)
    {
        ArgumentNullException.ThrowIfNull(app);
        app.UseWebSockets(new WebSocketOptions { KeepAliveInterval = TimeSpan.FromSeconds(15) });
        app.MapGet("/", () => "SCYDEBOX DemoHost (DEV ONLY, no TLS). WebSocket: " + WebSocketPath);
        app.MapGet("/healthz", () => Results.Ok("ok"));
        app.Map(WebSocketPath, async (HttpContext context, TimeProvider time, ILoggerFactory logs) =>
        {
            if (!context.WebSockets.IsWebSocketRequest)
            {
                return Results.BadRequest("WebSocket required");
            }

            using var socket = await context.WebSockets.AcceptWebSocketAsync().ConfigureAwait(false);
            var session = new ProtocolSession(
                new AgentIdentity("demo-" + Guid.NewGuid().ToString("N")[..8], Demo: true),
                new DemoTelemetryProvider(),
                new DemoActionExecutor(time),
                new DemoMediaProvider(time),
                time);
            using var connection = new DemoConnection(socket, session, time, logs.CreateLogger<DemoConnection>());
            await connection.RunAsync(context.RequestAborted).ConfigureAwait(false);
            return Results.Empty;
        });
    }
}

/// <summary>Pumps one WebSocket: inbound frames → session, session replies + telemetry → socket.</summary>
internal sealed class DemoConnection(WebSocket socket, ProtocolSession session, TimeProvider time, ILogger logger) : IDisposable
{
    private readonly SemaphoreSlim _sendLock = new(1, 1);

    public async Task RunAsync(CancellationToken cancellationToken)
    {
        using var cts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken);
        var telemetry = TelemetryLoopAsync(cts.Token);
        try
        {
            await ReceiveLoopAsync(cts.Token).ConfigureAwait(false);
        }
        catch (Exception ex) when (ex is WebSocketException or OperationCanceledException)
        {
            Log.ConnectionEnded(logger, ex);
        }
        finally
        {
            await cts.CancelAsync().ConfigureAwait(false);
            try
            {
                await telemetry.ConfigureAwait(false);
            }
            catch (OperationCanceledException)
            {
                // expected
            }
        }
    }

    private async Task ReceiveLoopAsync(CancellationToken ct)
    {
        var buffer = ArrayPool<byte>.Shared.Rent(ProtocolInfo.MaxFrameBytes + 1);
        try
        {
            while (socket.State == WebSocketState.Open)
            {
                var length = 0;
                ValueWebSocketReceiveResult result;
                do
                {
                    if (length > ProtocolInfo.MaxFrameBytes)
                    {
                        await socket.CloseAsync(WebSocketCloseStatus.MessageTooBig, "frame too large", ct).ConfigureAwait(false);
                        return;
                    }

                    result = await socket.ReceiveAsync(buffer.AsMemory(length, buffer.Length - length), ct).ConfigureAwait(false);
                    length += result.Count;
                }
                while (!result.EndOfMessage);

                if (result.MessageType == WebSocketMessageType.Close)
                {
                    await socket.CloseOutputAsync(WebSocketCloseStatus.NormalClosure, "bye", ct).ConfigureAwait(false);
                    return;
                }

                if (result.MessageType != WebSocketMessageType.Binary)
                {
                    await socket.CloseAsync(WebSocketCloseStatus.InvalidMessageType, "binary frames only", ct).ConfigureAwait(false);
                    return;
                }

                var replies = await session.HandleFrameAsync(buffer.AsMemory(0, length), ct).ConfigureAwait(false);
                foreach (var reply in replies)
                {
                    await SendAsync(reply, ct).ConfigureAwait(false);
                }

                if (session.ShouldClose)
                {
                    await socket.CloseAsync(WebSocketCloseStatus.PolicyViolation, "protocol error", ct).ConfigureAwait(false);
                    return;
                }
            }
        }
        finally
        {
            ArrayPool<byte>.Shared.Return(buffer);
        }
    }

    private async Task TelemetryLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            var delay = TimeSpan.FromMilliseconds(1000.0 / session.RateHz);
            await Task.Delay(delay, time, ct).ConfigureAwait(false);
            var frame = session.NextTelemetry();
            if (frame is not null && socket.State == WebSocketState.Open)
            {
                await SendAsync(frame, ct).ConfigureAwait(false);
            }
        }
    }

    public void Dispose() => _sendLock.Dispose();

    private async Task SendAsync(Envelope envelope, CancellationToken ct)
    {
        var bytes = envelope.ToByteArray();
        await _sendLock.WaitAsync(ct).ConfigureAwait(false);
        try
        {
            await socket.SendAsync(bytes, WebSocketMessageType.Binary, endOfMessage: true, ct).ConfigureAwait(false);
        }
        finally
        {
            _sendLock.Release();
        }
    }
}
