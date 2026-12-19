#!/usr/bin/env python3
"""
Start every PartTime backend service from a single terminal.

    python run-backend.py              MySQL + Mailpit + all six services
    python run-backend.py demo         H2 in each service + Mailpit (data resets)
    python run-backend.py --skip-build reuse the jars already built (no Maven)

It does the same thing as start-dev.bat for the backend -- build, containers,
then services in the required order with health checks -- but without six
console windows. Every service's log appears here with a coloured
[service-name] prefix, and Ctrl+C stops all of them at once.

Requires Java 21, Maven (unless --skip-build), Docker Desktop / Docker, and
Python 3.9+. Uses only the Python standard library.
"""

from __future__ import annotations

import argparse
import os
import queue
import shutil
import signal
import socket
import subprocess
import sys
import threading
import time
import urllib.request
from collections import deque
from pathlib import Path

ROOT = Path(__file__).resolve().parent
BACKEND = ROOT / "backend"

# Names, order, and health URLs mirror start-dev.bat.
#   profile: the data services accept --spring.profiles.active=demo
#   env:     extra environment variables for the process
#   smoke:   an extra URL that must answer after the service is healthy
SERVICES = [
    {
        "name": "config-server",
        "port": 8888,
        "health": "/actuator/health",
        "profile": False,
        "env": {},
        "smoke": None,
    },
    {
        "name": "discovery-server",
        "port": 8761,
        "health": "/actuator/health",
        "profile": False,
        "env": {},
        "smoke": None,
    },
    {
        "name": "auth-service",
        "port": 8081,
        "health": "/api/health",
        "profile": True,
        "env": {},
        "smoke": None,
    },
    {
        "name": "job-service",
        "port": 8082,
        "health": "/api/health",
        "profile": True,
        "env": {},
        "smoke": None,
    },
    {
        "name": "application-service",
        "port": 8083,
        "health": "/api/health",
        "profile": True,
        "env": {"MAIL_ENABLED": "true"},
        "smoke": None,
    },
    {
        "name": "api-gateway",
        "port": 8080,
        "health": "/api/health",
        "profile": False,
        "env": {},
        # Only answers once the gateway can find job-service in Eureka.
        "smoke": "/api/jobs",
    },
]

COLORS = {
    "config-server": "\033[36m",       # cyan
    "discovery-server": "\033[35m",    # magenta
    "auth-service": "\033[33m",        # yellow
    "job-service": "\033[32m",         # green
    "application-service": "\033[34m", # blue
    "api-gateway": "\033[31m",         # red
}
BOLD = "\033[1m"
RESET = "\033[0m"
USE_COLOR = False

# Health checks must never go through a corporate/system proxy.
HTTP = urllib.request.build_opener(urllib.request.ProxyHandler({}))
JAVA = ""
RECENT_LINES = 20


class Fail(Exception):
    """A startup or runtime failure with a message meant for the user."""

    def __init__(self, message: str, service: str | None = None):
        super().__init__(message)
        self.service = service


def say(text: str = "") -> None:
    print(text, flush=True)


# ---------------------------------------------------------------------------
# Console setup (colours, UTF-8 safety, window title)
# ---------------------------------------------------------------------------

def setup_console(no_color: bool) -> None:
    global USE_COLOR
    try:
        sys.stdout.reconfigure(errors="replace")
    except Exception:
        pass

    USE_COLOR = sys.stdout.isatty() and not no_color and not os.environ.get("NO_COLOR")

    if os.name == "nt":
        try:
            import ctypes

            kernel32 = ctypes.windll.kernel32
            kernel32.SetConsoleTitleW("PT backend - all services")
            if USE_COLOR:
                handle = kernel32.GetStdHandle(-11)  # stdout
                mode = ctypes.c_uint32()
                if kernel32.GetConsoleMode(handle, ctypes.byref(mode)):
                    # ENABLE_VIRTUAL_TERMINAL_PROCESSING = 0x0004
                    kernel32.SetConsoleMode(handle, mode.value | 0x0004)
                else:
                    USE_COLOR = False
        except Exception:
            USE_COLOR = False


# ---------------------------------------------------------------------------
# Log streaming: one reader thread per service -> queue -> main thread prints
# ---------------------------------------------------------------------------

def pump(name: str, pipe, messages: "queue.Queue[tuple[str, str]]") -> None:
    try:
        for line in iter(pipe.readline, ""):
            messages.put((name, line.rstrip("\r\n")))
    except (OSError, ValueError):
        pass
    finally:
        try:
            pipe.close()
        except OSError:
            pass


def drain(messages: "queue.Queue[tuple[str, str]]",
          recent: "dict[str, deque[str]]") -> None:
    while True:
        try:
            name, line = messages.get_nowait()
        except queue.Empty:
            return
        recent[name].append(line)
        if USE_COLOR:
            say(f"{COLORS.get(name, '')}[{name}]{RESET} {line}")
        else:
            say(f"[{name}] {line}")


# ---------------------------------------------------------------------------
# Pre-flight checks
# ---------------------------------------------------------------------------

def find_tool(name: str, hint: str) -> str:
    path = shutil.which(name)
    if not path:
        raise Fail(f"{name} was not found on PATH. {hint}")
    return path


def port_in_use(port: int) -> bool:
    try:
        with socket.create_connection(("127.0.0.1", port), timeout=0.5):
            return True
    except OSError:
        return False


def check_ports_free() -> None:
    busy = []
    for spec in SERVICES:
        if port_in_use(spec["port"]):
            busy.append((spec["name"], spec["port"]))
    if busy:
        lines = [f"  port {port} - {name}" for name, port in busy]
        raise Fail(
            "Some backend ports are already in use:\n"
            + "\n".join(lines)
            + "\nA previous stack may still be running. Close its windows "
              "(or press Ctrl+C in the old terminal), then try again."
        )


def find_jar(module: str) -> Path | None:
    direct = BACKEND / module / "target" / f"{module}-0.0.1-SNAPSHOT.jar"
    if direct.is_file():
        return direct
    for candidate in sorted((BACKEND / module / "target").glob("*-SNAPSHOT.jar")):
        return candidate
    return None


def check_jars() -> None:
    missing = []
    for spec in SERVICES:
        jar = find_jar(spec["name"])
        if jar is None:
            missing.append(spec["name"])
        else:
            spec["jar"] = jar
    if missing:
        raise Fail(
            "Missing jars for: " + ", ".join(missing)
            + ".\nRun without --skip-build (or run 'mvn -DskipTests package' in backend/)."
        )


# ---------------------------------------------------------------------------
# Build + containers (same steps as start-dev.bat)
# ---------------------------------------------------------------------------

def build_backend() -> None:
    mvn = find_tool(
        "mvn",
        "Install Maven 3.9+ and reopen this terminal (or pass --skip-build).",
    )
    say("")
    say("=== Building backend modules (mvn -DskipTests package) ===")
    cmd = [mvn, "-B", "-q", "-DskipTests", "package"]
    if os.name == "nt" and mvn.lower().endswith((".cmd", ".bat")):
        cmd = [os.environ.get("COMSPEC", "cmd.exe"), "/c", *cmd]
    try:
        result = subprocess.run(cmd, cwd=str(BACKEND))
    except OSError as exc:
        raise Fail(f"Could not run Maven: {exc}")
    if result.returncode != 0:
        raise Fail(
            "Maven build failed. Fix the errors above and run this script again.\n"
            "If a jar is locked, close any running services first."
        )
    say("Build OK.")


def run_compose(docker: str, *args: str) -> None:
    result = subprocess.run([docker, "compose", *args], cwd=str(ROOT))
    if result.returncode != 0:
        raise Fail(
            f"'docker compose {' '.join(args)}' failed. "
            "Is Docker Desktop running?"
        )


def start_containers(docker: str, demo: bool) -> None:
    say("")
    say("=== Starting containers ===")
    if demo:
        say("DEMO mode: only Mailpit is needed (each service uses in-memory H2).")
        run_compose(docker, "up", "-d", "mailpit")
        return

    run_compose(docker, "up", "-d")
    say("Waiting for MySQL to become healthy...")
    deadline = time.monotonic() + 180
    while time.monotonic() < deadline:
        try:
            result = subprocess.run(
                [docker, "inspect", "--format", "{{.State.Health.Status}}",
                 "parttime-mysql"],
                capture_output=True,
                text=True,
            )
        except OSError:
            result = None
        if result is not None and result.returncode == 0 \
                and result.stdout.strip() == "healthy":
            say("MySQL is healthy.")
            return
        time.sleep(2)
    raise Fail(
        "MySQL did not become healthy. Check: docker compose logs mysql\n"
        "Make sure Docker Desktop is running."
    )


# ---------------------------------------------------------------------------
# Services
# ---------------------------------------------------------------------------

def http_ok(url: str) -> bool:
    try:
        with HTTP.open(url, timeout=2) as response:
            return 200 <= response.status < 400
    except Exception:
        return False


def spawn_service(spec: dict, demo: bool,
                  messages: "queue.Queue[tuple[str, str]]") -> dict:
    jar = spec.get("jar") or find_jar(spec["name"])
    if jar is None:
        raise Fail(f"No jar found for {spec['name']}. Run without --skip-build.",
                   spec["name"])
    cmd = [JAVA, "-Xmx256m", "-jar", str(jar)]
    if demo and spec["profile"]:
        cmd.append("--spring.profiles.active=demo")
    env = os.environ.copy()
    env.update(spec["env"])

    try:
        proc = subprocess.Popen(
            cmd,
            cwd=str(BACKEND),
            env=env,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            text=True,
            encoding="utf-8",
            errors="replace",
            bufsize=1,
        )
    except OSError as exc:
        raise Fail(f"Could not start {spec['name']}: {exc}", spec["name"])

    threading.Thread(
        target=pump, args=(spec["name"], proc.stdout, messages), daemon=True
    ).start()
    return {"spec": spec, "proc": proc}


def wait_ready(spec: dict, path: str, running: list[dict],
               messages: "queue.Queue[tuple[str, str]]",
               recent: "dict[str, deque[str]]", timeout: int = 90) -> None:
    url = f"http://127.0.0.1:{spec['port']}{path}"
    label = f"http://localhost:{spec['port']}{path}"
    deadline = time.monotonic() + timeout
    while time.monotonic() < deadline:
        for entry in running:
            code = entry["proc"].poll()
            if code is not None:
                name = entry["spec"]["name"]
                raise Fail(
                    f"{name} exited with code {code} during startup "
                    f"(while waiting for {label}).",
                    spec["name"],
                )
        drain(messages, recent)
        if http_ok(url):
            say(f"  ready: {label}")
            return
        time.sleep(0.6)
    raise Fail(
        f"Timed out after {timeout}s waiting for {label} "
        f"({spec['name']}).", spec["name"]
    )


def stop_all(running: list[dict]) -> None:
    """Ask every service to stop, then force-kill whatever is left."""
    if not running:
        return
    for entry in reversed(running):
        proc = entry["proc"]
        if proc.poll() is None:
            try:
                proc.terminate()
            except OSError:
                pass

    deadline = time.monotonic() + 8
    for entry in reversed(running):
        proc = entry["proc"]
        remaining = max(0.0, deadline - time.monotonic())
        try:
            proc.wait(timeout=remaining)
        except subprocess.TimeoutExpired:
            try:
                proc.kill()
            except OSError:
                pass
        except (OSError, ValueError):
            pass
    for entry in running:
        try:
            entry["proc"].wait(timeout=2)
        except Exception:
            pass


# ---------------------------------------------------------------------------
# Main
# ---------------------------------------------------------------------------

def parse_args(argv):
    parser = argparse.ArgumentParser(
        prog="run-backend.py",
        description="Start all PartTime backend microservices in this one terminal.",
    )
    parser.add_argument(
        "mode",
        nargs="?",
        choices=("mysql", "demo"),
        default=None,
        help="'demo' runs the services on in-memory H2 instead of MySQL "
             "(same as --demo)",
    )
    parser.add_argument(
        "--demo",
        action="store_true",
        help="use in-memory H2 databases; all data resets on restart",
    )
    parser.add_argument(
        "--skip-build",
        action="store_true",
        help="skip 'mvn package' and reuse the jars already in backend/*/target",
    )
    parser.add_argument(
        "--no-color",
        action="store_true",
        help="plain [service] prefixes instead of coloured ones",
    )
    args = parser.parse_args(argv)
    args.demo = args.demo or args.mode == "demo"
    return args


def _on_stop_signal(signum, frame):
    # Treat SIGTERM like Ctrl+C so children are shut down too instead of
    # being left running on their ports.
    raise KeyboardInterrupt


def main(argv=None) -> int:
    global JAVA
    args = parse_args(argv)
    setup_console(args.no_color)
    try:
        signal.signal(signal.SIGTERM, _on_stop_signal)
    except (ValueError, OSError, AttributeError):
        pass

    messages: "queue.Queue[tuple[str, str]]" = queue.Queue()
    recent: "dict[str, deque[str]]" = {
        spec["name"]: deque(maxlen=RECENT_LINES) for spec in SERVICES
    }
    running: list[dict] = []
    return_code = 0

    try:
        check_ports_free()
        JAVA = find_tool("java", "Install JDK 21 and reopen this terminal.")
        docker = find_tool(
            "docker",
            "Install/start Docker Desktop and reopen this terminal.",
        )
        if not args.skip_build:
            build_backend()
        check_jars()

        # Build first, then start containers: if Maven fails we never
        # needlessly start MySQL.
        start_containers(docker, args.demo)

        for spec in SERVICES:
            say("")
            say(f"=== Starting {spec['name']} on http://localhost:{spec['port']} ===")
            entry = spawn_service(spec, args.demo, messages)
            running.append(entry)
            wait_ready(spec, spec["health"], running, messages, recent)
            if spec["smoke"]:
                wait_ready(spec, spec["smoke"], running, messages, recent,
                           timeout=120)

        say("")
        say("=" * 60)
        say(f"  {BOLD if USE_COLOR else ''}Backend is up.{RESET if USE_COLOR else ''}")
        say("  API:         http://localhost:8080/api")
        say("  Mail inbox:  http://localhost:8025   (application emails)")
        say("  Eureka:      http://localhost:8761")
        say("  Config:      http://localhost:8888")
        if args.demo:
            say("  Mode:        DEMO (H2 - data resets on restart)")
        else:
            say("  Mode:        MySQL on port 3307")
        say("")
        say("  Press Ctrl+C to stop all backend services.")
        say("  (Frontend: run start-frontend.bat or 'npm run dev' in frontend/)")
        say("=" * 60)
        say("")

        while True:
            drain(messages, recent)
            for entry in running:
                code = entry["proc"].poll()
                if code is not None:
                    name = entry["spec"]["name"]
                    raise Fail(
                        f"{name} stopped unexpectedly (exit code {code}).", name
                    )
            time.sleep(0.4)

    except KeyboardInterrupt:
        say("")
        say("Stopping all services...")
    except Fail as exc:
        say("")
        say(f"ERROR: {exc}")
        if exc.service and recent.get(exc.service):
            say(f"--- last output from {exc.service} ---")
            for line in list(recent[exc.service])[-15:]:
                say(f"  {line}")
        return_code = 1
    finally:
        stop_all(running)
        if running:
            say("All services stopped.")

    return return_code


if __name__ == "__main__":
    sys.exit(main())
