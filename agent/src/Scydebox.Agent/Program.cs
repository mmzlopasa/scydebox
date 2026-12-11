// SCYDEBOX agent. Phase 0 placeholder: tray, WSS, pairing and providers arrive in Phase 1 (PLAN.md §5).
using Scydebox.Agent;

Console.WriteLine(AgentInfo.Banner);
if (args.Contains("--version", StringComparer.Ordinal))
{
    return 0;
}

Console.WriteLine("This is a Phase 0 build: the agent does not do anything yet. Pairing arrives in Phase 1.");
return 0;
