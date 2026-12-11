using Scydebox.Agent;

namespace Scydebox.Agent.Tests;

public class AgentInfoTests
{
    [Fact]
    public void Banner_names_protocol_range() =>
        Assert.Contains("protocol 1..1", AgentInfo.Banner, StringComparison.Ordinal);
}
