"""Unit tests for scripts/build.py. No STAR-CCM+ install required - subprocess is mocked."""

import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))

from scripts import build


class FakeProcess:
    """Stands in for subprocess.Popen: yields fixed stdout lines and a return code."""

    def __init__(self, lines, returncode):
        self.stdout = iter(lines)
        self.returncode = returncode

    def wait(self):
        return self.returncode


def write(path: Path, text: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")


class LoadCaseConfigTests(unittest.TestCase):
    def test_reads_valid_case_config(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            case_path = tmp_path / "case.toml"
            write(
                case_path,
                """
                [template]
                name = "channel_baseline"

                [build]
                macro = "java-template/BuildTemplate1.java"
                output_dir = "results/channel_baseline"
                """,
            )
            case = build.load_case_config(case_path)
            self.assertEqual(case.name, "channel_baseline")
            self.assertEqual(case.macro, Path("java-template/BuildTemplate1.java"))
            self.assertEqual(case.output_dir, Path("results/channel_baseline"))
            self.assertEqual(case.extra_args, [])

    def test_missing_file_raises_config_error(self):
        with self.assertRaises(build.ConfigError):
            build.load_case_config(Path("does/not/exist.toml"))

    def test_missing_key_raises_config_error(self):
        with tempfile.TemporaryDirectory() as tmp:
            case_path = Path(tmp) / "case.toml"
            write(case_path, "[template]\nname = \"x\"\n")
            with self.assertRaises(build.ConfigError):
                build.load_case_config(case_path)


class LoadLocalConfigTests(unittest.TestCase):
    def test_reads_valid_local_config(self):
        with tempfile.TemporaryDirectory() as tmp:
            local_path = Path(tmp) / "local.toml"
            write(local_path, '[starccm]\nexecutable = "/opt/starccm+/starccm+"\n')
            local = build.load_local_config(local_path)
            self.assertEqual(local.executable, Path("/opt/starccm+/starccm+"))

    def test_missing_file_raises_config_error(self):
        with self.assertRaises(build.ConfigError):
            build.load_local_config(Path("does/not/exist.toml"))


class BuildCommandTests(unittest.TestCase):
    def test_flag_order(self):
        executable = Path("/bin/starccm+")
        macro = Path("/repo/macro.java")
        command = build.build_command(executable, macro, [])
        self.assertEqual(command, [str(executable), "-new", "-batch", str(macro)])

    def test_extra_args_appended(self):
        command = build.build_command(Path("/bin/starccm+"), Path("/repo/macro.java"), ["-power"])
        self.assertEqual(command[-1], "-power")


class MainTests(unittest.TestCase):
    def _write_configs(self, tmp_path: Path, output_dir: Path):
        macro_path = tmp_path / "java-template" / "BuildTemplate1.java"
        write(macro_path, "public class BuildTemplate1 {}\n")

        case_path = tmp_path / "config" / "case.toml"
        write(
            case_path,
            f"""
            [template]
            name = "channel_baseline"

            [build]
            macro = "{macro_path.as_posix()}"
            output_dir = "{output_dir.as_posix()}"
            """,
        )

        local_path = tmp_path / "config" / "local.toml"
        write(local_path, '[starccm]\nexecutable = "/opt/starccm+/starccm+"\n')

        return case_path, local_path

    def test_dry_run_exits_zero_without_running_starccm(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, local_path = self._write_configs(tmp_path, output_dir)

            with mock.patch.object(build.subprocess, "Popen") as popen:
                exit_code = build.main(
                    ["--case", str(case_path), "--local-config", str(local_path), "--dry-run"]
                )
                popen.assert_not_called()
            self.assertEqual(exit_code, 0)

    def test_successful_run_renames_sim_file(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, local_path = self._write_configs(tmp_path, output_dir)

            def fake_popen(command, cwd, **kwargs):
                # Simulate the macro saving "simulation.sim" in STAR's working directory.
                write(Path(cwd) / "simulation.sim", "fake sim contents")
                return FakeProcess(["STAR-CCM+ stub output\n"], 0)

            with mock.patch.object(build.subprocess, "Popen", side_effect=fake_popen):
                exit_code = build.main(["--case", str(case_path), "--local-config", str(local_path)])

            self.assertEqual(exit_code, 0)
            self.assertTrue((output_dir / "channel_baseline.sim").exists())
            self.assertTrue((output_dir / "build.log").exists())

    def test_nonzero_starccm_exit_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, local_path = self._write_configs(tmp_path, output_dir)

            with mock.patch.object(
                build.subprocess, "Popen",
                side_effect=lambda command, cwd, **kwargs: FakeProcess(["error\n"], 1),
            ):
                exit_code = build.main(["--case", str(case_path), "--local-config", str(local_path)])
            self.assertEqual(exit_code, 2)

    def test_missing_sim_after_success_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, local_path = self._write_configs(tmp_path, output_dir)

            with mock.patch.object(
                build.subprocess, "Popen",
                side_effect=lambda command, cwd, **kwargs: FakeProcess(["ok\n"], 0),
            ):
                exit_code = build.main(["--case", str(case_path), "--local-config", str(local_path)])
            self.assertEqual(exit_code, 2)

    def test_executable_not_found_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, local_path = self._write_configs(tmp_path, output_dir)

            with mock.patch.object(build.subprocess, "Popen", side_effect=FileNotFoundError):
                exit_code = build.main(["--case", str(case_path), "--local-config", str(local_path)])
            self.assertEqual(exit_code, 1)

    def test_missing_local_config_key_is_reported(self):
        with tempfile.TemporaryDirectory() as tmp:
            tmp_path = Path(tmp)
            output_dir = tmp_path / "results" / "channel_baseline"
            case_path, _ = self._write_configs(tmp_path, output_dir)

            bad_local_path = tmp_path / "config" / "bad_local.toml"
            write(bad_local_path, "[starccm]\n")

            exit_code = build.main(["--case", str(case_path), "--local-config", str(bad_local_path)])
            self.assertEqual(exit_code, 1)


if __name__ == "__main__":
    unittest.main()
