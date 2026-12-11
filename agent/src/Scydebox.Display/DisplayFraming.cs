namespace Scydebox.Display;

/// <summary>
/// Second-screen stream framing (PLAN.md §5 Phase 6): <c>[u32 len][u8 type][payload]</c>, little endian.
/// Phase 0 defines the frame types only; the pipeline arrives in Phase 6.
/// </summary>
internal enum FrameType : byte
{
    Config = 1,
    Frame = 2,
    CursorShape = 3,
    CursorPos = 4,
    Ping = 5,
}

internal static class DisplayFraming
{
    public const int Port = 47801;
    public const int HeaderBytes = 5;

    /// <summary>1340 is not a multiple of 16: encode 1344×800 and crop in the SPS.</summary>
    public static int AlignTo16(int pixels) => (pixels + 15) & ~15;
}
