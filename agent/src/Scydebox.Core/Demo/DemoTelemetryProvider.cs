using Scydebox.Core.Telemetry;
using Scydebox.Protocol.V1;

namespace Scydebox.Core.Demo;

/// <summary>Fake but plausible telemetry for the DemoHost and tests. Deterministic for a given seed.</summary>
public sealed class DemoTelemetryProvider : ITelemetryProvider
{
    private readonly Random _random;
    private readonly Dictionary<uint, float> _state = new();
    private readonly Dictionary<uint, Sensor> _byId;

    public DemoTelemetryProvider(int seed = 7)
    {
        _random = new Random(seed);
        Sensors =
        [
            Make(1, "cpu.load.total", "CPU", SensorKind.Load, "%", 0, 100, "cpu", 34),
            Make(2, "cpu.temp.package", "CPU temperature", SensorKind.Temperature, "°C", 20, 105, "cpu", 52),
            Make(3, "gpu0.load", "GPU", SensorKind.Load, "%", 0, 100, "gpu0", 61),
            Make(4, "gpu0.temp.edge", "GPU temperature", SensorKind.Temperature, "°C", 20, 110, "gpu0", 67),
            Make(5, "gpu0.vram.used", "VRAM", SensorKind.Data, "B", 0, 8f * 1024 * 1024 * 1024, "gpu0", 3.1f * 1024 * 1024 * 1024),
            Make(6, "mem.used", "RAM", SensorKind.Data, "B", 0, 32f * 1024 * 1024 * 1024, "mem", 18.4f * 1024 * 1024 * 1024),
            Make(7, "net0.down", "Download", SensorKind.Throughput, "B/s", 0, 125_000_000, "net0", 5_250_000),
            Make(8, "net0.up", "Upload", SensorKind.Throughput, "B/s", 0, 125_000_000, "net0", 375_000),
        ];
        _byId = Sensors.ToDictionary(s => s.Id);
    }

    public IReadOnlyList<Sensor> Sensors { get; }

    public void Sample(IReadOnlyCollection<uint> sensorIds, IDictionary<uint, float> into)
    {
        foreach (var id in sensorIds)
        {
            if (!_byId.TryGetValue(id, out var sensor))
            {
                continue;
            }

            var range = sensor.Max - sensor.Min;
            var current = _state[id];
            // Random walk with a gentle pull back to the starting value.
            var next = current + (((float)_random.NextDouble() - 0.5f) * range * 0.06f);
            next = Math.Clamp(next, sensor.Min, sensor.Max);
            _state[id] = next;
            into[id] = next;
        }
    }

    private Sensor Make(uint id, string key, string label, SensorKind kind, string unit, float min, float max, string group, float start)
    {
        _state[id] = start;
        return new Sensor { Id = id, Key = key, Label = label, Kind = kind, Unit = unit, Min = min, Max = max, Group = group };
    }
}
