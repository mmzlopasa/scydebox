using System.Net.WebSockets;
using Google.Protobuf;
using Microsoft.AspNetCore.Builder;
using Microsoft.AspNetCore.Hosting;
using Microsoft.AspNetCore.TestHost;
using Microsoft.Extensions.DependencyInjection;
using Scydebox.DemoHost;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Tests;

/// <summary>End-to-end over a real WebSocket against the in-memory DemoHost.</summary>
public sealed class DemoHostTests : IAsyncLifetime
{
    private WebApplication? _app;
    private readonly CancellationToken _ct = TestContext.Current.CancellationToken;

    public async ValueTask InitializeAsync()
    {
        var builder = WebApplication.CreateSlimBuilder();
        builder.WebHost.UseTestServer();
        builder.Services.AddSingleton(TimeProvider.System);
        _app = builder.Build();
        DemoHostApp.Map(_app);
        await _app.StartAsync();
    }

    public async ValueTask DisposeAsync()
    {
        if (_app is not null)
        {
            await _app.DisposeAsync();
        }
    }

    [Fact]
    public async Task Tablet_handshake_then_telemetry_streams()
    {
        var client = _app!.GetTestServer().CreateWebSocketClient();
        using var ws = await client.ConnectAsync(new Uri("ws://localhost" + DemoHostApp.WebSocketPath), _ct);

        await SendAsync(ws, new Envelope
        {
            Id = 1,
            Hello = new Hello { Role = Hello.Types.Role.Tablet, ProtocolMin = 1, ProtocolMax = 1, DisplayName = "Test" },
        });

        var ack = await ReceiveAsync(ws);
        Assert.Equal(Envelope.PayloadOneofCase.HelloAck, ack.PayloadCase);
        var catalog = await ReceiveAsync(ws);
        Assert.Equal(Envelope.PayloadOneofCase.SensorCatalog, catalog.PayloadCase);
        Assert.Equal(Envelope.PayloadOneofCase.NowPlaying, (await ReceiveAsync(ws)).PayloadCase);

        var cpu = catalog.SensorCatalog.Sensors.Single(s => s.Key == "cpu.load.total").Id;
        await SendAsync(ws, new Envelope { Id = 2, Subscribe = new Subscribe { SensorIds = { cpu }, RateHz = 4 } });

        var telemetry = await ReceiveAsync(ws);
        Assert.Equal(Envelope.PayloadOneofCase.TelemetryFrame, telemetry.PayloadCase);
        Assert.InRange(telemetry.TelemetryFrame.Values[cpu], 0f, 100f);
    }

    [Fact]
    public async Task Protocol_mismatch_closes_connection()
    {
        var client = _app!.GetTestServer().CreateWebSocketClient();
        using var ws = await client.ConnectAsync(new Uri("ws://localhost" + DemoHostApp.WebSocketPath), _ct);

        await SendAsync(ws, new Envelope { Id = 1, Hello = new Hello { Role = Hello.Types.Role.Tablet, ProtocolMin = 9, ProtocolMax = 9 } });

        var error = await ReceiveAsync(ws);
        Assert.Equal(Error.Types.Code.ProtocolMismatch, error.Error.Code);

        var buffer = new byte[16];
        var close = await ws.ReceiveAsync(buffer, _ct);
        Assert.Equal(WebSocketMessageType.Close, close.MessageType);
        Assert.Equal(WebSocketCloseStatus.PolicyViolation, ws.CloseStatus);
    }

    private Task SendAsync(WebSocket ws, Envelope e) =>
        ws.SendAsync(e.ToByteArray(), WebSocketMessageType.Binary, endOfMessage: true, _ct);

    private async Task<Envelope> ReceiveAsync(WebSocket ws)
    {
        using var timeout = CancellationTokenSource.CreateLinkedTokenSource(_ct);
        timeout.CancelAfter(TimeSpan.FromSeconds(10));
        var buffer = new byte[64 * 1024];
        var length = 0;
        WebSocketReceiveResult result;
        do
        {
            result = await ws.ReceiveAsync(new ArraySegment<byte>(buffer, length, buffer.Length - length), timeout.Token);
            length += result.Count;
        }
        while (!result.EndOfMessage);

        return Envelope.Parser.ParseFrom(buffer, 0, length);
    }
}
