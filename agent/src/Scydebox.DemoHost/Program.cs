// SCYDEBOX DemoHost: the real protocol with fake data, for the cloud, CI emulator tests and UI work.
// DEV ONLY: plain ws:// without TLS, no pairing, no tokens. Never ship or expose this.
using Scydebox.DemoHost;

var app = DemoHostApp.Build(args);
app.Lifetime.ApplicationStarted.Register(() => Log.DevOnly(app.Logger, string.Join(", ", app.Urls)));
await app.RunAsync().ConfigureAwait(false);
