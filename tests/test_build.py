"""Unit tests for scripts/build.py. No STAR-CCM+ install needed - subprocess is mocked."""

import contextlib
import io
import os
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


def write(path: Path, text: str = "") -> Path:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(text, encoding="utf-8")
    return path


class TempDirTestCase(unittest.TestCase):
    """Runs each test inside an empty working directory (tmp/work)."""

    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.tmp = Path(tmp.name).resolve()
        self.work = self.tmp / "work"
        self.work.mkdir()
        previous = os.getcwd()
        os.chdir(self.work)
        self.addCleanup(os.chdir, previous)

        self.macro = write(self.tmp / "templates" / "Macro1.java", "class Macro1 {}")

    def use_local_config(self, text=None) -> Path:
        """Point build.LOCAL_CONFIG at a temp file. Default: a valid config."""
        executable = write(self.tmp / "bin" / "starccm+")
        path = write(
            self.tmp / "local.toml",
            f'[starccm]\nexecutable = "{executable.as_posix()}"\n' if text is None else text,
        )
        patcher = mock.patch.object(build, "LOCAL_CONFIG", path)
        patcher.start()
        self.addCleanup(patcher.stop)
        return path


class SimulationTemplateTests(TempDirTestCase):
    def test_java_input_uses_defaults(self):
        template = build.SimulationTemplate(self.macro, None)
        self.assertEqual(template.macro, self.macro)
        self.assertEqual(template.name, "Macro1")
        self.assertEqual(template.output_dir, self.work / "results" / "Macro1")

    def test_creates_output_dir_and_sets_paths(self):
        template = build.SimulationTemplate(self.macro, Path("out"))
        self.assertTrue((self.work / "out").is_dir())
        self.assertEqual(template.log_path, self.work / "out" / "build.log")
        self.assertEqual(template.sim_path, self.work / "out" / "simulation.sim")

    def test_classpath_has_macro_folder_and_java_template(self):
        template = build.SimulationTemplate(self.macro, None)
        expected = [str(self.macro.parent), str(build.REPO_ROOT / "java-template")]
        self.assertEqual(template.classpath.split(os.pathsep), expected)

    def test_relative_java_input_resolves_against_pwd(self):
        write(self.work / "Local.java")
        template = build.SimulationTemplate(Path("Local.java"), None)
        self.assertEqual(template.macro, self.work / "Local.java")

    def test_toml_input_reads_build_table(self):
        case = write(
            self.tmp / "templates" / "case.toml",
            '[build]\nmacro = "Macro1.java"\nname = "demo"\noutput_dir = "out/demo"\n',
        )
        template = build.SimulationTemplate(case, None)
        self.assertEqual(template.macro, self.macro)  # relative to the TOML folder
        self.assertEqual(template.name, "demo")
        self.assertEqual(template.output_dir, self.work / "out" / "demo")  # relative to PWD

    def test_toml_without_name_or_output_dir_uses_defaults(self):
        case = write(self.tmp / "templates" / "case.toml", '[build]\nmacro = "Macro1.java"\n')
        template = build.SimulationTemplate(case, None)
        self.assertEqual(template.name, "Macro1")
        self.assertEqual(template.output_dir, self.work / "results" / "Macro1")

    def test_cli_output_dir_beats_toml(self):
        case = write(
            self.tmp / "templates" / "case.toml",
            '[build]\nmacro = "Macro1.java"\noutput_dir = "from_toml"\n',
        )
        template = build.SimulationTemplate(case, Path("from_cli"))
        self.assertEqual(template.output_dir, self.work / "from_cli")

    def test_toml_without_macro_names_the_key(self):
        case = write(self.tmp / "case.toml", '[build]\nname = "x"\n')
        with self.assertRaisesRegex(build.BuildError, r"build\.macro"):
            build.SimulationTemplate(case, None)

    def test_toml_with_missing_macro_file(self):
        case = write(self.tmp / "case.toml", '[build]\nmacro = "nope.java"\n')
        with self.assertRaisesRegex(build.BuildError, "macro not found"):
            build.SimulationTemplate(case, None)

    def test_invalid_toml(self):
        case = write(self.tmp / "case.toml", "this is = = not toml")
        with self.assertRaisesRegex(build.BuildError, "not valid TOML"):
            build.SimulationTemplate(case, None)

    def test_unknown_suffix(self):
        other = write(self.tmp / "notes.txt")
        with self.assertRaisesRegex(build.BuildError, r"\.java macro or a \.toml"):
            build.SimulationTemplate(other, None)

    def test_missing_input_file(self):
        with self.assertRaisesRegex(build.BuildError, "input file not found"):
            build.SimulationTemplate(Path("missing.java"), None)

    def test_errors_point_to_readme(self):
        with self.assertRaisesRegex(build.BuildError, "README.md"):
            build.SimulationTemplate(Path("missing.java"), None)


class LoadExecutableTests(TempDirTestCase):
    def test_valid_config(self):
        self.use_local_config()
        self.assertEqual(build.load_executable(), self.tmp / "bin" / "starccm+")

    def test_missing_config_file(self):
        with mock.patch.object(build, "LOCAL_CONFIG", self.tmp / "none.toml"):
            with self.assertRaisesRegex(build.BuildError, "README.md, Setup"):
                build.load_executable()

    def test_missing_key(self):
        self.use_local_config("[starccm]\n")
        with self.assertRaisesRegex(build.BuildError, r"starccm\.executable"):
            build.load_executable()

    def test_executable_not_found(self):
        self.use_local_config('[starccm]\nexecutable = "/no/such/starccm+"\n')
        with self.assertRaisesRegex(build.BuildError, "executable not found"):
            build.load_executable()


class MainTests(TempDirTestCase):
    def setUp(self):
        super().setUp()
        self.use_local_config()

    def run_main(self, argv, popen):
        """Run main() with Popen mocked. Return (exit code, stderr text)."""
        err = io.StringIO()
        with mock.patch.object(build.subprocess, "Popen", side_effect=popen):
            with contextlib.redirect_stderr(err), contextlib.redirect_stdout(io.StringIO()):
                return build.main(argv), err.getvalue()

    @staticmethod
    def saving_popen(returncode=0):
        """Fake STAR-CCM+: the macro saves simulation.sim in the working directory."""

        def popen(command, cwd, **kwargs):
            if returncode == 0:
                write(Path(cwd) / "simulation.sim", "fake sim")
            return FakeProcess(["STAR output\n"], returncode)

        return popen

    def test_java_input_builds_sim_and_log(self):
        out = self.tmp / "out"
        code, _ = self.run_main([str(self.macro), "--output-dir", str(out)], self.saving_popen())
        self.assertEqual(code, 0)
        self.assertTrue((out / "simulation.sim").is_file())
        self.assertIn("STAR output", (out / "build.log").read_text(encoding="utf-8"))

    def test_toml_name_sets_default_output_dir(self):
        case = write(
            self.tmp / "templates" / "case.toml",
            '[build]\nmacro = "Macro1.java"\nname = "demo"\n',
        )
        code, _ = self.run_main([str(case)], self.saving_popen())
        self.assertEqual(code, 0)
        self.assertTrue((self.work / "results" / "demo" / "simulation.sim").is_file())

    def test_star_command_line(self):
        seen = {}

        def popen(command, cwd, **kwargs):
            seen["command"], seen["cwd"] = command, Path(cwd)
            return self.saving_popen()(command, cwd)

        out = self.tmp / "out"
        self.run_main([str(self.macro), "--output-dir", str(out)], popen)
        executable, *flags = seen["command"]
        classpath = os.pathsep.join([str(self.macro.parent), str(build.REPO_ROOT / "java-template")])
        self.assertEqual(flags, ["-new", "-classpath", classpath, "-batch", str(self.macro)])
        self.assertEqual(seen["cwd"], out)

    def test_setup_error_exits_one_with_readme_pointer(self):
        code, err = self.run_main(["missing.java"], self.saving_popen())
        self.assertEqual(code, 1)
        self.assertIn("error:", err)
        self.assertIn("README.md", err)

    def test_nonzero_star_exit_exits_two(self):
        out = self.tmp / "out"
        code, err = self.run_main(
            [str(self.macro), "--output-dir", str(out)], self.saving_popen(returncode=1)
        )
        self.assertEqual(code, 2)
        self.assertIn("build.log", err)
        self.assertIn("README.md", err)

    @staticmethod
    def no_licence_popen(commands, power_works):
        """Fake STAR-CCM+ with no licence for a normal session. A Power Session works if power_works."""

        def popen(command, cwd, **kwargs):
            commands.append(command)
            if "-power" in command and power_works:
                write(Path(cwd) / "simulation.sim", "fake sim")
                return FakeProcess(["Power Session output\n"], 0)
            return FakeProcess(["Failed to get all licenses needed for this job\n"], 8)

        return popen

    def test_no_licence_runs_again_as_power_session(self):
        commands = []
        out = self.tmp / "out"
        code, err = self.run_main(
            [str(self.macro), "--output-dir", str(out)], self.no_licence_popen(commands, power_works=True)
        )
        self.assertEqual(code, 0)
        self.assertEqual(len(commands), 2)
        self.assertNotIn("-power", commands[0])
        self.assertEqual(commands[1][1], "-power")
        self.assertIn("Power Session", err)
        self.assertTrue((out / "simulation.sim").is_file())

    def test_log_holds_only_the_power_session_run(self):
        out = self.tmp / "out"
        self.run_main(
            [str(self.macro), "--output-dir", str(out)], self.no_licence_popen([], power_works=True)
        )
        log = (out / "build.log").read_text(encoding="utf-8")
        self.assertIn("Power Session output", log)
        self.assertNotIn("Failed to get all licenses", log)

    def test_no_licence_for_both_sessions_exits_two(self):
        commands = []
        code, err = self.run_main(
            [str(self.macro), "--output-dir", str(self.tmp / "out")],
            self.no_licence_popen(commands, power_works=False),
        )
        self.assertEqual(code, 2)
        self.assertEqual(len(commands), 2)
        self.assertIn("build.log", err)

    def test_other_failure_does_not_try_a_power_session(self):
        commands = []

        def popen(command, cwd, **kwargs):
            commands.append(command)
            return FakeProcess(["macro compile error\n"], 1)

        code, _ = self.run_main([str(self.macro), "--output-dir", str(self.tmp / "out")], popen)
        self.assertEqual(code, 2)
        self.assertEqual(len(commands), 1)

    def test_missing_sim_after_success_exits_two(self):
        popen = lambda command, cwd, **kwargs: FakeProcess(["ok\n"], 0)
        code, err = self.run_main([str(self.macro), "--output-dir", str(self.tmp / "out")], popen)
        self.assertEqual(code, 2)
        self.assertIn("simulation.sim", err)

    def test_missing_executable_exits_one(self):
        self.use_local_config('[starccm]\nexecutable = "/no/such/starccm+"\n')
        code, err = self.run_main([str(self.macro), "--output-dir", str(self.tmp / "out")], self.saving_popen())
        self.assertEqual(code, 1)
        self.assertIn("executable not found", err)

    def test_cannot_start_star_exits_one(self):
        popen = mock.Mock(side_effect=PermissionError("denied"))
        code, err = self.run_main([str(self.macro), "--output-dir", str(self.tmp / "out")], popen)
        self.assertEqual(code, 1)
        self.assertIn("cannot start STAR-CCM+", err)


if __name__ == "__main__":
    unittest.main()
