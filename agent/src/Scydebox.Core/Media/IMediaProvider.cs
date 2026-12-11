using Scydebox.Protocol.V1;

namespace Scydebox.Core.Media;

/// <summary>Now playing + transport controls. Windows GSMTC implementation arrives in Phase 4.</summary>
public interface IMediaProvider
{
    NowPlaying Current { get; }

    /// <summary>Applies a command; returns the new state.</summary>
    NowPlaying Apply(MediaCommand command);
}
