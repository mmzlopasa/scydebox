using Scydebox.Display;

namespace Scydebox.Display.Tests;

public class DisplayFramingTests
{
    [Theory]
    [InlineData(1340, 1344)]
    [InlineData(800, 800)]
    [InlineData(1, 16)]
    public void Width_is_aligned_to_macroblocks(int input, int expected) =>
        Assert.Equal(expected, DisplayFraming.AlignTo16(input));
}
