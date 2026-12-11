using System.Reflection;
using Scydebox.Core.Protocol;

namespace Scydebox.Agent;

internal static class AgentInfo
{
    public static string Version =>
        typeof(AgentInfo).Assembly.GetCustomAttribute<AssemblyInformationalVersionAttribute>()?.InformationalVersion ?? "0.0.0";

    public static string Banner =>
        $"SCYDEBOX agent {Version} (protocol {ProtocolInfo.Min}..{ProtocolInfo.Max})";
}
