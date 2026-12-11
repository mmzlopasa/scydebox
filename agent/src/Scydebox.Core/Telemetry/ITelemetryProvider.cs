using Scydebox.Protocol.V1;

namespace Scydebox.Core.Telemetry;

/// <summary>
/// A source of sensor values. Windows providers (PDH, ADL, NVML, LHM) implement this in later phases;
/// every one has a Demo implementation so tests never depend on hardware (CLAUDE.md rule 24).
/// </summary>
public interface ITelemetryProvider
{
    /// <summary>Sensors this provider can report. Ids are stable for the lifetime of the process.</summary>
    IReadOnlyList<Sensor> Sensors { get; }

    /// <summary>Current values for the requested ids; unknown ids are skipped.</summary>
    void Sample(IReadOnlyCollection<uint> sensorIds, IDictionary<uint, float> into);
}
