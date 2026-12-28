#!/usr/bin/env python3
"""Install a trusted local FCM Guard build on one authorized test device."""
import argparse
from pathlib import Path
import re
import subprocess
import sys


def install(apk, allow_legacy, run=subprocess.run):
    def attempt(*extra):
        result = run(["adb", "install", "-r", *extra, str(apk)], stdout=subprocess.PIPE,
                     stderr=subprocess.STDOUT, text=True, errors="replace")
        print(result.stdout, end="")
        return result

    normal = attempt()
    if normal.returncode == 0:
        return 0
    # HyperOS -29 alone is ambiguous. Never retry a signature, downgrade, or policy failure.
    if not re.search(r"\[INSTALL_FAILED_DEPRECATED_SDK_VERSION: [^\n\]]*found 22\b", normal.stdout):
        return normal.returncode
    if not allow_legacy:
        print("Android blocked target SDK 22. Only for a trusted FCM Guard test APK, "
              "rerun with --allow-legacy-target to use Android's per-install exception.",
              file=sys.stderr)
        return normal.returncode
    print("Retrying this APK once with Android's low-target test option.")
    return attempt("--bypass-low-target-sdk-block").returncode


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path, help="Local APK from the project release or your build")
    parser.add_argument("--allow-legacy-target", action="store_true",
                        help="Allow a single target-22 retry. Use only for a trusted build.")
    args = parser.parse_args()
    if not args.apk.is_file() or args.apk.suffix.lower() != ".apk":
        parser.error("Provide an existing .apk file")
    try:
        return install(args.apk.resolve(), args.allow_legacy_target)
    except OSError as error:
        parser.error(f"Cannot run adb. Check Android Platform Tools and PATH ({error})")


if __name__ == "__main__":
    sys.exit(main())
