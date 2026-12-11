using Google.Protobuf;
using Scydebox.Core.Actions;
using Scydebox.Core.Media;
using Scydebox.Core.Telemetry;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Protocol;

/// <summary>Who this agent is, as told to the tablet in HelloAck.</summary>
public sealed record AgentIdentity(string AgentId, bool Demo);

/// <summary>
/// Transport-independent protocol state machine for one connection (docs/PROTOCOL.md).
/// Validates every inbound message (CLAUDE.md rule 13) and produces the replies to send.
/// </summary>
public sealed class ProtocolSession(
    AgentIdentity identity,
    ITelemetryProvider telemetry,
    IActionExecutor actions,
    IMediaProvider media,
    TimeProvider time)
{
    public const int MaxNameLength = 64;
    public const int MaxCapabilities = 32;
    public const int MaxCapabilityLength = 32;
    public const int MaxSubscribedSensors = 256;
    public const int MaxActionRefLength = 256;
    public const int MaxActionArgs = 16;
    public const uint MinRateHz = 1;
    public const uint MaxRateHz = 4;

    private ulong _nextId;
    private uint[] _subscribed = [];

    public uint? NegotiatedVersion { get; private set; }

    public Hello? Peer { get; private set; }

    /// <summary>Set when the connection must be closed after the returned replies are sent.</summary>
    public bool ShouldClose { get; private set; }

    public IReadOnlyCollection<uint> Subscribed => _subscribed;

    public uint RateHz { get; private set; } = MinRateHz;

    /// <summary>Parses and handles one binary frame.</summary>
    public async Task<IReadOnlyList<Envelope>> HandleFrameAsync(ReadOnlyMemory<byte> frame, CancellationToken cancellationToken)
    {
        if (frame.Length > ProtocolInfo.MaxFrameBytes)
        {
            return Fatal(0, Error.Types.Code.BadRequest, "frame too large");
        }

        Envelope envelope;
        try
        {
            envelope = Envelope.Parser.ParseFrom(frame.Span);
        }
        catch (InvalidProtocolBufferException)
        {
            return Fatal(0, Error.Types.Code.BadRequest, "malformed frame");
        }

        return await HandleAsync(envelope, cancellationToken).ConfigureAwait(false);
    }

    public async Task<IReadOnlyList<Envelope>> HandleAsync(Envelope envelope, CancellationToken cancellationToken)
    {
        ArgumentNullException.ThrowIfNull(envelope);

        if (NegotiatedVersion is null)
        {
            return envelope.PayloadCase == Envelope.PayloadOneofCase.Hello
                ? OnHello(envelope)
                : Fatal(envelope.Id, Error.Types.Code.Unauthorized, "hello required first");
        }

        switch (envelope.PayloadCase)
        {
            case Envelope.PayloadOneofCase.Ping:
                return [Reply(envelope.Id, e => e.Pong = new Pong { PingSentAt = envelope.Ping.SentAt, ReceivedAt = Now() })];

            case Envelope.PayloadOneofCase.Subscribe:
                return OnSubscribe(envelope);

            case Envelope.PayloadOneofCase.ActionInvoke:
                return await OnActionAsync(envelope, cancellationToken).ConfigureAwait(false);

            case Envelope.PayloadOneofCase.MediaCommand:
                return OnMedia(envelope);

            case Envelope.PayloadOneofCase.Hello:
                return [ErrorReply(envelope.Id, Error.Types.Code.BadRequest, "hello already done")];

            default:
                return [ErrorReply(envelope.Id, Error.Types.Code.Unsupported, $"unsupported payload {envelope.PayloadCase}")];
        }
    }

    /// <summary>A telemetry frame for the current subscription, or null when nothing is subscribed.</summary>
    public Envelope? NextTelemetry()
    {
        if (NegotiatedVersion is null || _subscribed.Length == 0)
        {
            return null;
        }

        var frame = new TelemetryFrame { SampledAt = Now() };
        telemetry.Sample(_subscribed, frame.Values);
        return Reply(0, e => e.TelemetryFrame = frame);
    }

    /// <summary>The current now-playing state, pushed after HelloAck and after every change.</summary>
    public Envelope NowPlayingEnvelope() => Reply(0, e => e.NowPlaying = media.Current);

    private List<Envelope> OnHello(Envelope envelope)
    {
        var hello = envelope.Hello;
        if (hello.Role is not (Hello.Types.Role.Tablet or Hello.Types.Role.Studio))
        {
            return Fatal(envelope.Id, Error.Types.Code.BadRequest, "unexpected role");
        }

        if (hello.DisplayName.Length > MaxNameLength
            || hello.SoftwareVersion.Length > MaxNameLength
            || hello.Capabilities.Count > MaxCapabilities
            || hello.Capabilities.Any(c => c.Length > MaxCapabilityLength))
        {
            return Fatal(envelope.Id, Error.Types.Code.BadRequest, "hello field out of range");
        }

        var version = ProtocolInfo.Negotiate(hello.ProtocolMin, hello.ProtocolMax);
        if (version is null)
        {
            return Fatal(
                envelope.Id,
                Error.Types.Code.ProtocolMismatch,
                $"agent speaks {ProtocolInfo.Min}..{ProtocolInfo.Max}, peer {hello.ProtocolMin}..{hello.ProtocolMax}");
        }

        NegotiatedVersion = version;
        Peer = hello;
        var catalog = new SensorCatalog();
        catalog.Sensors.AddRange(telemetry.Sensors);
        return
        [
            Reply(envelope.Id, e => e.HelloAck = new HelloAck { ProtocolVersion = version.Value, AgentId = identity.AgentId, Demo = identity.Demo }),
            Reply(0, e => e.SensorCatalog = catalog),
            NowPlayingEnvelope(),
        ];
    }

    private List<Envelope> OnSubscribe(Envelope envelope)
    {
        var sub = envelope.Subscribe;
        if (sub.SensorIds.Count > MaxSubscribedSensors)
        {
            return [ErrorReply(envelope.Id, Error.Types.Code.BadRequest, "too many sensors")];
        }

        var known = telemetry.Sensors.Select(s => s.Id).ToHashSet();
        foreach (var id in sub.SensorIds)
        {
            if (!known.Contains(id))
            {
                return [ErrorReply(envelope.Id, Error.Types.Code.BadRequest, $"unknown sensor {id}")];
            }
        }

        _subscribed = sub.SensorIds.Distinct().ToArray();
        RateHz = Math.Clamp(sub.RateHz == 0 ? MinRateHz : sub.RateHz, MinRateHz, MaxRateHz);
        return [];
    }

    private async Task<List<Envelope>> OnActionAsync(Envelope envelope, CancellationToken cancellationToken)
    {
        var invoke = envelope.ActionInvoke;
        if (invoke.ActionRef.Length is 0 or > MaxActionRefLength || invoke.Args.Count > MaxActionArgs)
        {
            return [ErrorReply(envelope.Id, Error.Types.Code.BadRequest, "invalid action")];
        }

        var result = await actions.InvokeAsync(invoke, cancellationToken).ConfigureAwait(false);
        return [Reply(envelope.Id, e => e.ActionResult = result)];
    }

    private List<Envelope> OnMedia(Envelope envelope)
    {
        var cmd = envelope.MediaCommand;
        if (cmd.Command == MediaCommand.Types.Command.Unspecified || !Enum.IsDefined(cmd.Command) || cmd.SeekToMs < 0)
        {
            return [ErrorReply(envelope.Id, Error.Types.Code.BadRequest, "invalid media command")];
        }

        var state = media.Apply(cmd);
        return [Reply(envelope.Id, e => e.NowPlaying = state)];
    }

    private List<Envelope> Fatal(ulong replyTo, Error.Types.Code code, string message)
    {
        ShouldClose = true;
        return [ErrorReply(replyTo, code, message)];
    }

    private Envelope ErrorReply(ulong replyTo, Error.Types.Code code, string message) =>
        Reply(replyTo, e => e.Error = new Error { Code = code, Message = message });

    private Envelope Reply(ulong replyTo, Action<Envelope> fill)
    {
        var e = new Envelope { Id = Interlocked.Increment(ref _nextId), ReplyTo = replyTo };
        fill(e);
        return e;
    }

    private long Now() => time.GetUtcNow().ToUnixTimeMilliseconds();
}
