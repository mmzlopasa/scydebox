using Scydebox.Core.Actions;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Demo;

/// <summary>Accepts every action and flips a per-reference toggle, so the tablet can show live state.</summary>
public sealed class DemoActionExecutor(TimeProvider time) : IActionExecutor
{
    private readonly Dictionary<string, bool> _toggles = new(StringComparer.Ordinal);

    public Task<ActionResult> InvokeAsync(ActionInvoke invoke, CancellationToken cancellationToken)
    {
        ArgumentNullException.ThrowIfNull(invoke);
        bool on;
        lock (_toggles)
        {
            on = !_toggles.GetValueOrDefault(invoke.ActionRef);
            _toggles[invoke.ActionRef] = on;
        }

        return Task.FromResult(new ActionResult
        {
            Ok = true,
            NewState = on ? "on" : "off",
            SentAt = invoke.SentAt,
            DoneAt = time.GetUtcNow().ToUnixTimeMilliseconds(),
        });
    }
}
