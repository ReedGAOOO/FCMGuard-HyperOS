import subprocess
import unittest
from unittest.mock import Mock

from install_fcmguard import install


class InstallerTest(unittest.TestCase):
    def check_install(self, output, allowed, retry, final=0):
        run = Mock(side_effect=[
            subprocess.CompletedProcess([], 0 if output == "Success" else 1, output),
            subprocess.CompletedProcess([], final, "Retry result"),
        ])
        result = install("test build.apk", allowed, run)
        cmd = ["adb", "install", "-r"]
        self.assertEqual(run.call_args_list[0][0][0], cmd + ["test build.apk"])
        self.assertEqual(run.call_count, 2 if retry else 1)
        if retry:
            self.assertEqual(run.call_args_list[1][0][0],
                             cmd + ["--bypass-low-target-sdk-block", "test build.apk"])
        self.assertEqual(result, final if retry else int(output != "Success"))

    def test_normal(self):
        self.check_install("Success", True, False)

    def test_android_14_and_15(self):
        for minimum in (23, 24):
            reason = ("Failure [INSTALL_FAILED_DEPRECATED_SDK_VERSION: "
                      f"App package must target at least SDK version {minimum}, but found 22]")
            self.check_install(reason, False, False)
            self.check_install(reason, True, True)
            self.check_install(reason, True, True, 1)

    def test_do_not_guess(self):
        for reason in ("-29", "INSTALL_FAILED_UPDATE_INCOMPATIBLE", "INSTALL_FAILED_USER_RESTRICTED",
                       "Failure [INSTALL_FAILED_DEPRECATED_SDK_VERSION: found 21]",
                       "adb: more than one device/emulator"):
            self.check_install(reason, True, False)
