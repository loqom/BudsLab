# Galaxy Buds Core (SM-R410) Bluetooth Protocol Notes

## Clean-Room & Licensing Policy
Open-source projects such as *GalaxyBudsClient* are licensed under **GPLv3**. Buds Lab does **not** copy GPLv3 code. Instead, `:core:bluetooth` implements an independent, capability-based Android Bluetooth manager.

## Capability Status

| Capability | Status | Implementation |
|---|---|---|
| Paired Device & A2DP Detection | Supported | `BluetoothAdapter.bondedDevices` + `BluetoothProfile.A2DP` |
| Audio Route & Sample Rate | Supported | `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` |
| Overall Battery Level | Supported (OS-dependent) | `ACTION_BATTERY_LEVEL_CHANGED` / `getBatteryLevel` |
| SDP Service UUID Discovery | Supported | `BluetoothDevice.fetchUuidsWithSdp()` |
| RFCOMM SPP Socket Probe | Supported (Read-only) | `createRfcommSocketToServiceRecord(00001101-...)` |
| L/R/Case Battery & ANC/Ambient | Requires Hardware Verification | Blocked from sending unverified proprietary vendor packets |
