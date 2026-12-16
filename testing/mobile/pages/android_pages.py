import subprocess
from dataclasses import dataclass


@dataclass
class AndroidDeviceHelper:
    adb_path: str
    package_name: str

    def connected_devices(self) -> list[str]:
        try:
            out = subprocess.check_output([self.adb_path, "devices"], text=True, timeout=5)
            lines = [ln.strip() for ln in out.splitlines()[1:] if ln.strip()]
            return [ln.split()[0] for ln in lines if ln.endswith("\tdevice") or " device" in ln]
        except Exception:
            return []

    def is_package_installed(self, serial: str) -> bool:
        try:
            out = subprocess.check_output(
                [self.adb_path, "-s", serial, "shell", "pm", "list", "packages", self.package_name],
                text=True,
                timeout=8,
            )
            return f"package:{self.package_name}" in out
        except Exception:
            return False
