"""Capture launcher screenshots on a disposable emulator after the APK is installed."""
import argparse
import itertools
from pathlib import Path
import subprocess
import time


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    adb = ["adb", "-s", args.serial]

    def shell(*cmd):
        return subprocess.check_output(adb + ["shell", *cmd], timeout=25, text=True).strip()

    if shell("getprop", "ro.kernel.qemu") != "1":
        raise SystemExit("This test changes display settings on a disposable emulator only")
    args.output.mkdir(parents=True, exist_ok=False)
    saved = [(scope, key, shell("settings", "get", scope, key)) for scope, key in
             [("system","font_scale"), ("system","user_rotation"), ("system","accelerometer_rotation")]]
    sizes = shell("wm","size")
    previous_size = next((line.split(":")[-1].strip() for line in sizes.splitlines() if "Override" in line), "reset")
    density = shell("wm","density")
    previous_density = next((line.split(":")[-1].strip() for line in density.splitlines() if "Override" in line), "reset")
    try:
        shell("am","start","-W","-n","org.aalupaat.home/.MainActivity")
        shell("settings","put","system","accelerometer_rotation","0")
        for dp, scale, rotation in itertools.product([320, 393, 600],["1.0","1.3","1.5","2.0"],[0,1]):
            shell("wm","size", f"{dp*2}x{dp*3}")
            shell("wm","density","320")
            shell("settings","put","system","font_scale",scale)
            shell("settings","put","system","user_rotation",str(rotation))
            time.sleep(1)
            if "org.aalupaat.home" not in shell("dumpsys","activity","activities").partition("mResumedActivity:")[-1].splitlines()[0]:
                raise RuntimeError("Launcher is not confirmed in foreground")
            png = subprocess.check_output(adb+["exec-out","screencap","-p"],timeout=30)
            if not png.startswith(b"\x89PNG\r\n\x1a\n"):
                raise RuntimeError("Invalid screenshot")
            (args.output/f"home-{dp}dp-scale{scale}-rotation{rotation}.png").write_bytes(png)
    finally:
        shell("wm","size",previous_size)
        shell("wm","density",previous_density)
        for scope,key,value in saved:
            if value == "null":
                shell("settings","delete",scope,key)
            else:
                shell("settings","put",scope,key,value)


if __name__ == "__main__":
    main()
