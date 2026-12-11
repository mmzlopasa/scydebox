using Google.Protobuf;
using Scydebox.Core.Demo;
using Scydebox.Core.Protocol;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Tests;

public class ProtocolSessionTests
{
    private readonly CancellationToken _ct = TestContext.Current.CancellationToken;

    private static ProtocolSession NewSession()
    {
        var time = TimeProvider.System;
        return new ProtocolSession(new AgentIdentity("test", Demo: true), new DemoTelemetryProvider(), new DemoActionExecutor(time), new DemoMediaProvider(time), time);
    }

    private static Envelope TabletHello(uint min = 1, uint max = 1) => new()
    {
        Id = 1,
        Hello = new Hello { Role = Hello.Types.Role.Tablet, ProtocolMin = min, ProtocolMax = max, SoftwareVersion = "0.0.1", DisplayName = "Test tablet" },
    };

    [Fact]
    public async Task Hello_returns_ack_catalog_and_now_playing()
    {
        var session = NewSession();
        var replies = await session.HandleAsync(TabletHello(), _ct);

        Assert.Equal(Envelope.PayloadOneofCase.HelloAck, replies[0].PayloadCase);
        Assert.Equal(1u, replies[0].HelloAck.ProtocolVersion);
        Assert.True(replies[0].HelloAck.Demo);
        Assert.Equal(1ul, replies[0].ReplyTo);
        Assert.Equal(Envelope.PayloadOneofCase.SensorCatalog, replies[1].PayloadCase);
        Assert.NotEmpty(replies[1].SensorCatalog.Sensors);
        Assert.Equal(Envelope.PayloadOneofCase.NowPlaying, replies[2].PayloadCase);
        Assert.False(session.ShouldClose);
    }

    [Fact]
    public async Task Anything_before_hello_is_rejected_and_closes()
    {
        var session = NewSession();
        var replies = await session.HandleAsync(new Envelope { Id = 1, Ping = new Ping { SentAt = 1 } }, _ct);

        Assert.Equal(Error.Types.Code.Unauthorized, Assert.Single(replies).Error.Code);
        Assert.True(session.ShouldClose);
    }

    [Fact]
    public async Task Incompatible_protocol_is_rejected()
    {
        var session = NewSession();
        var replies = await session.HandleAsync(TabletHello(min: 5, max: 9), _ct);

        Assert.Equal(Error.Types.Code.ProtocolMismatch, Assert.Single(replies).Error.Code);
        Assert.True(session.ShouldClose);
        Assert.Null(session.NegotiatedVersion);
    }

    [Fact]
    public async Task Agent_role_is_rejected()
    {
        var session = NewSession();
        var hello = TabletHello();
        hello.Hello.Role = Hello.Types.Role.Agent;
        var replies = await session.HandleAsync(hello, _ct);

        Assert.Equal(Error.Types.Code.BadRequest, Assert.Single(replies).Error.Code);
        Assert.True(session.ShouldClose);
    }

    [Fact]
    public async Task Oversized_hello_fields_are_rejected()
    {
        var session = NewSession();
        var hello = TabletHello();
        hello.Hello.DisplayName = new string('x', ProtocolSession.MaxNameLength + 1);

        var replies = await session.HandleAsync(hello, _ct);

        Assert.Equal(Error.Types.Code.BadRequest, Assert.Single(replies).Error.Code);
    }

    [Fact]
    public async Task Malformed_and_oversized_frames_are_rejected()
    {
        var malformed = NewSession();
        var replies = await malformed.HandleFrameAsync(new byte[] { 0xFF, 0xFF, 0xFF }, _ct);
        Assert.Equal(Error.Types.Code.BadRequest, Assert.Single(replies).Error.Code);
        Assert.True(malformed.ShouldClose);

        var big = NewSession();
        replies = await big.HandleFrameAsync(new byte[ProtocolInfo.MaxFrameBytes + 1], _ct);
        Assert.Equal(Error.Types.Code.BadRequest, Assert.Single(replies).Error.Code);
    }

    [Fact]
    public async Task Subscribe_clamps_rate_and_rejects_unknown_ids()
    {
        var session = NewSession();
        await session.HandleAsync(TabletHello(), _ct);

        Assert.Null(session.NextTelemetry());

        var ok = await session.HandleAsync(new Envelope { Id = 2, Subscribe = new Subscribe { SensorIds = { 1, 3 }, RateHz = 60 } }, _ct);
        Assert.Empty(ok);
        Assert.Equal(ProtocolSession.MaxRateHz, session.RateHz);

        var frame = session.NextTelemetry();
        Assert.NotNull(frame);
        Assert.Equal([1u, 3u], frame.TelemetryFrame.Values.Keys.Order());

        var bad = await session.HandleAsync(new Envelope { Id = 3, Subscribe = new Subscribe { SensorIds = { 999 } } }, _ct);
        Assert.Equal(Error.Types.Code.BadRequest, Assert.Single(bad).Error.Code);
        Assert.False(session.ShouldClose);
    }

    [Fact]
    public async Task Ping_and_action_round_trip()
    {
        var session = NewSession();
        await session.HandleAsync(TabletHello(), _ct);

        var pong = Assert.Single(await session.HandleAsync(new Envelope { Id = 5, Ping = new Ping { SentAt = 42 } }, _ct));
        Assert.Equal(42, pong.Pong.PingSentAt);
        Assert.Equal(5ul, pong.ReplyTo);

        var result = Assert.Single(await session.HandleAsync(
            new Envelope { Id = 6, ActionInvoke = new ActionInvoke { ActionRef = "media:play_pause", Gesture = Gesture.Tap, SentAt = 100 } }, _ct));
        Assert.True(result.ActionResult.Ok);
        Assert.Equal(100, result.ActionResult.SentAt);
        Assert.True(result.ActionResult.DoneAt >= 100);

        var invalid = Assert.Single(await session.HandleAsync(new Envelope { Id = 7, ActionInvoke = new ActionInvoke() }, _ct));
        Assert.Equal(Error.Types.Code.BadRequest, invalid.Error.Code);
    }

    [Fact]
    public async Task Media_command_changes_state_and_invalid_is_rejected()
    {
        var session = NewSession();
        await session.HandleAsync(TabletHello(), _ct);

        var next = Assert.Single(await session.HandleAsync(
            new Envelope { Id = 8, MediaCommand = new MediaCommand { Command = MediaCommand.Types.Command.Next } }, _ct));
        Assert.Equal("Glass Cockpit", next.NowPlaying.Title);

        var bad = Assert.Single(await session.HandleAsync(
            new Envelope { Id = 9, MediaCommand = new MediaCommand { Command = MediaCommand.Types.Command.Seek, SeekToMs = -1 } }, _ct));
        Assert.Equal(Error.Types.Code.BadRequest, bad.Error.Code);
    }

    [Fact]
    public async Task Envelope_survives_wire_round_trip()
    {
        var session = NewSession();
        var replies = await session.HandleFrameAsync(TabletHello().ToByteArray(), _ct);
        Assert.Equal(Envelope.PayloadOneofCase.HelloAck, replies[0].PayloadCase);
    }
}
