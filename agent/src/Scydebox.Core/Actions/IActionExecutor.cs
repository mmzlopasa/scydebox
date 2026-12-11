using Scydebox.Protocol.V1;

namespace Scydebox.Core.Actions;

/// <summary>Runs a portable action reference (PLAN.md §2.1). The real engine arrives in Phase 3.</summary>
public interface IActionExecutor
{
    Task<ActionResult> InvokeAsync(ActionInvoke invoke, CancellationToken cancellationToken);
}
