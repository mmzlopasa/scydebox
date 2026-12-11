namespace Scydebox.Core.Protocol;

/// <summary>Protocol range this agent speaks (docs/PROTOCOL.md). Raised only with additive proto changes.</summary>
public static class ProtocolInfo
{
    public const uint Min = 1;
    public const uint Max = 1;

    /// <summary>Largest accepted inbound frame. Anything bigger is rejected before parsing.</summary>
    public const int MaxFrameBytes = 64 * 1024;

    /// <summary>
    /// Highest version both sides speak, or <c>null</c> when the ranges do not overlap.
    /// </summary>
    public static uint? Negotiate(uint peerMin, uint peerMax, uint ourMin = Min, uint ourMax = Max)
    {
        if (peerMin == 0 || peerMax < peerMin)
        {
            return null;
        }

        var low = Math.Max(peerMin, ourMin);
        var high = Math.Min(peerMax, ourMax);
        return low <= high ? high : null;
    }
}
