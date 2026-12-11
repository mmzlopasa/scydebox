using Scydebox.Core.Protocol;

namespace Scydebox.Core.Tests;

public class ProtocolInfoTests
{
    [Theory]
    [InlineData(1u, 1u, 1u, 1u, 1u)]
    [InlineData(1u, 3u, 1u, 2u, 2u)]
    [InlineData(2u, 5u, 1u, 3u, 3u)]
    public void Negotiate_picks_highest_common_version(uint pMin, uint pMax, uint oMin, uint oMax, uint expected) =>
        Assert.Equal(expected, ProtocolInfo.Negotiate(pMin, pMax, oMin, oMax));

    [Theory]
    [InlineData(3u, 4u, 1u, 2u)]
    [InlineData(0u, 1u, 1u, 1u)]
    [InlineData(2u, 1u, 1u, 3u)]
    public void Negotiate_rejects_disjoint_or_invalid_ranges(uint pMin, uint pMax, uint oMin, uint oMax) =>
        Assert.Null(ProtocolInfo.Negotiate(pMin, pMax, oMin, oMax));
}
