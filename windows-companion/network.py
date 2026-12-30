"""Read-only adapter selection for QR pairing; never changes firewall settings."""
import ipaddress
import json
import re
import socket
import subprocess
import sys
from dataclasses import dataclass


def allowed_host(address):
    try:
        ip = ipaddress.IPv4Address(address)
    except ipaddress.AddressValueError:
        return False
    return (ip == ipaddress.IPv4Address("127.0.0.1") or
            any(ip in ipaddress.IPv4Network(net) for net in
                ("10.0.0.0/8", "172.16.0.0/12", "192.168.0.0/16", "169.254.0.0/16")))


@dataclass(frozen=True)
class Adapter:
    address: str
    name: str
    physical: bool = False
    gateway: bool = False
    wifi: bool = False

    def rank(self):
        # Prefer usable LAN interfaces over APIPA and virtual/VPN adapters.
        return (self.address.startswith("169.254."), not self.physical,
                not self.gateway, not self.wifi, self.name.casefold(),
                int(ipaddress.IPv4Address(self.address)))


def parse_adapters(payload):
    rows = json.loads(payload)
    if isinstance(rows, dict):
        rows = [rows]
    if not isinstance(rows, list):
        return []
    adapters = {}
    for row in rows:
        if not isinstance(row, dict):
            continue
        address = row.get("address")
        if not isinstance(address, str) or not allowed_host(address) or address == "127.0.0.1":
            continue
        name = str(row.get("name") or "Network adapter")
        description = str(row.get("description") or "")
        physical = row.get("physical") is True
        virtual = re.search(r"vpn|virtual|hyper-v|wsl|vmware|virtualbox|tailscale|wireguard|tap-windows", name + " " + description, re.I)
        wifi = bool(re.search(r"wi[- ]?fi|wireless|wlan|802\.11", name + " " + description, re.I))
        adapter = Adapter(address, name, physical and not virtual, row.get("gateway") is True, wifi)
        if address not in adapters or adapter.rank() < adapters[address].rank():
            adapters[address] = adapter
    return sorted(adapters.values(), key=Adapter.rank)


# Enumerate active adapters only. No changes, no elevation, no remote probes.
_ADAPTER_SCRIPT = r"""
[Console]::OutputEncoding = [System.Text.UTF8Encoding]::new($false)
$ErrorActionPreference = 'Stop'
$rows = @(foreach ($cfg in Get-NetIPConfiguration -All) {
    if ($cfg.NetAdapter.Status -eq 'Up') {
        foreach ($ip in $cfg.IPv4Address) {
            [pscustomobject]@{
                address = $ip.IPAddress
                name = $cfg.InterfaceAlias
                description = $cfg.NetAdapter.InterfaceDescription
                physical = [bool]$cfg.NetAdapter.HardwareInterface
                gateway = [bool]($cfg.IPv4DefaultGateway.NextHop)
            }
        }
    }
})
ConvertTo-Json -InputObject $rows -Compress
"""


def local_adapters():
    if sys.platform == "win32":
        try:
            result = subprocess.run(
                ["powershell.exe", "-NoProfile", "-NonInteractive", "-Command", _ADAPTER_SCRIPT],
                capture_output=True, encoding="utf-8", errors="replace", timeout=4, check=True,
                creationflags=getattr(subprocess, "CREATE_NO_WINDOW", 0))
            # An empty valid inventory is authoritative; don't guess a stale address.
            return parse_adapters(result.stdout)
        except (OSError, subprocess.SubprocessError, ValueError):
            pass
    try:
        addresses = {item[4][0] for item in socket.getaddrinfo(socket.gethostname(), None, socket.AF_INET)}
    except OSError:
        addresses = set()
    return sorted((Adapter(addr, "Local IPv4 (unverified adapter)") for addr in addresses
                   if allowed_host(addr) and addr != "127.0.0.1"), key=Adapter.rank)
