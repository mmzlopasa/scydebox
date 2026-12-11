using Scydebox.Core.Media;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Demo;

/// <summary>A fictional track that "plays" on the server clock.</summary>
public sealed class DemoMediaProvider(TimeProvider time) : IMediaProvider
{
    private const long DurationMs = 214_000;
    private readonly object _gate = new();
    private long _positionMs = 83_000;
    private long _positionAt = time.GetUtcNow().ToUnixTimeMilliseconds();
    private bool _playing = true;
    private int _track;

    private static readonly (string Title, string Artist)[] Tracks =
    [
        ("Midnight Telemetry", "Demo Artist"),
        ("Glass Cockpit", "Demo Artist"),
        ("Low Latency", "Example Ensemble"),
    ];

    public NowPlaying Current
    {
        get
        {
            lock (_gate)
            {
                return Snapshot();
            }
        }
    }

    public NowPlaying Apply(MediaCommand command)
    {
        ArgumentNullException.ThrowIfNull(command);
        lock (_gate)
        {
            Settle();
            switch (command.Command)
            {
                case MediaCommand.Types.Command.PlayPause:
                    _playing = !_playing;
                    break;
                case MediaCommand.Types.Command.Next:
                    _track = (_track + 1) % Tracks.Length;
                    _positionMs = 0;
                    break;
                case MediaCommand.Types.Command.Previous:
                    _track = (_track + Tracks.Length - 1) % Tracks.Length;
                    _positionMs = 0;
                    break;
                case MediaCommand.Types.Command.Seek:
                    _positionMs = Math.Clamp(command.SeekToMs, 0, DurationMs);
                    break;
                default:
                    break;
            }

            return Snapshot();
        }
    }

    private void Settle()
    {
        var now = time.GetUtcNow().ToUnixTimeMilliseconds();
        if (_playing)
        {
            _positionMs = (_positionMs + (now - _positionAt)) % DurationMs;
        }

        _positionAt = now;
    }

    private NowPlaying Snapshot()
    {
        Settle();
        var (title, artist) = Tracks[_track];
        return new NowPlaying
        {
            State = _playing ? NowPlaying.Types.State.Playing : NowPlaying.Types.State.Paused,
            Title = title,
            Artist = artist,
            Album = "Demo",
            PositionMs = _positionMs,
            PositionAt = _positionAt,
            DurationMs = DurationMs,
            Source = "DemoHost",
        };
    }
}
