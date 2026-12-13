#!/usr/bin/env python3
"""Лаунчер всего проекта SoundWave.

Запускает всё нужное для работы сервиса:
  1. PostgreSQL (проверяет доступность БД; при необходимости поднимает
     docker-compose или службу Windows);
  2. backend (REST API, Gradle bootRun);
  3. веб-клиент (Vaadin, Gradle bootRun);
  4. desktop-клиент (Python + Flet).

Порты берутся из аргументов командной строки (по умолчанию 8080/8081);
если порт занят, автоматически подбирается следующий свободный, а клиенты
получают актуальный адрес backend'а. Остановка всего — Ctrl+C.

Пример:
    python run_all.py
    python run_all.py --backend-port 8090 --no-desktop
"""
from __future__ import annotations

import argparse
import os
import shutil
import socket
import subprocess
import sys
import time
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent
IS_WINDOWS = os.name == "nt"

# Ожидание старта: Gradle с демоном может быть медленным, Vaadin в dev-режиме
# при первом запуске собирает frontend
BACKEND_TIMEOUT_S = 240
WEB_TIMEOUT_S = 300
DB_TIMEOUT_S = 90


# ---------------------------------------------------------------- утилиты

def log(prefix: str, message: str) -> None:
    print(f"[{prefix}] {message}", flush=True)


def parse_env_file() -> dict[str, str]:
    """Мини-парсер .env в корне проекта (KEY=VALUE, комментарии #-строки)."""
    env_file = ROOT / ".env"
    result: dict[str, str] = {}
    if not env_file.exists():
        return result
    for line in env_file.read_text(encoding="utf-8", errors="replace").splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, _, value = line.partition("=")
        result[key.strip()] = value.strip().strip('"').strip("'")
    return result


def db_host_port(env: dict[str, str]) -> tuple[str, int]:
    """Хост и порт PostgreSQL из DB_URL (jdbc:postgresql://host:port/db)."""
    url = env.get("DB_URL", "jdbc:postgresql://localhost:5432/soundwave")
    host, port = "localhost", 5432
    if "://" in url:
        rest = url.split("://", 1)[1]
        hostport, _, _ = rest.partition("/")
        host, _, maybe_port = hostport.partition(":")
        if maybe_port.isdigit():
            port = int(maybe_port)
        elif "@" in hostport:  # jdbc:postgresql://user:pass@host:port
            host = hostport.split("@")[-1].partition(":")[0]
    return host or "localhost", port


def tcp_open(host: str, port: int) -> bool:
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as sock:
        sock.settimeout(1.5)
        return sock.connect_ex((host, port)) == 0


def port_free(port: int) -> bool:
    return not tcp_open("localhost", port)


def find_free_port(preferred: int, taken: set[int] | None = None) -> int:
    """Предпочтительный порт, а если занят — следующий свободный.

    taken — порты, уже отданные в этом запуске (чтобы два сервиса не
    выбрали один и тот же «свободный» порт гонкой).
    """
    port = preferred
    while port in (taken or ()) or not port_free(port):
        if port >= preferred + 50:
            break
        port += 1
    if taken is not None:
        taken.add(port)
    if port != preferred:
        log("port", f"порт {preferred} занят, беру {port}")
    return port


def wait_tcp(host: str, port: int, timeout_s: int) -> bool:
    deadline = time.time() + timeout_s
    while time.time() < deadline:
        if tcp_open(host, port):
            return True
        time.sleep(2)
    return tcp_open(host, port)


def wait_http(url: str, timeout_s: int, proc: subprocess.Popen | None = None) -> bool:
    """Ждёт HTTP-ответа (не 5xx); если процесс умер раньше — false."""
    deadline = time.time() + timeout_s
    while time.time() < deadline:
        if proc is not None and proc.poll() is not None:
            return False
        try:
            with urllib.request.urlopen(url, timeout=3) as response:
                if response.status < 500:
                    return True
        except Exception:
            pass
        time.sleep(2)
    return False


def kill_tree(proc: subprocess.Popen | None) -> None:
    """Останавливает процесс и всё его дерево (gradle-демоны, java и т.п.)."""
    if proc is None or proc.poll() is not None:
        return
    if IS_WINDOWS:
        subprocess.run(["taskkill", "/F", "/T", "/PID", str(proc.pid)],
                       capture_output=True)
    else:
        proc.terminate()
        try:
            proc.wait(timeout=10)
        except subprocess.TimeoutExpired:
            proc.kill()


# ---------------------------------------------------------------- шаги

def ensure_database(host: str, port: int, skip_check: bool) -> bool:
    if skip_check:
        log("db", f"проверка БД пропущена (--skip-db); предполагаю PostgreSQL на {host}:{port}")
        return True
    if tcp_open(host, port):
        log("db", f"PostgreSQL уже доступен на {host}:{port}")
        return True

    log("db", f"PostgreSQL на {host}:{port} не отвечает, пробую поднять...")
    if shutil.which("docker"):
        log("db", "docker compose up -d")
        subprocess.run(["docker", "compose", "up", "-d"], cwd=ROOT, check=False)
        if wait_tcp(host, port, DB_TIMEOUT_S):
            log("db", "БД поднята через docker compose")
            return True

    if IS_WINDOWS:
        log("db", "пробую запустить службу PostgreSQL Windows")
        subprocess.run(
            ["powershell", "-NoProfile", "-Command",
             "Get-Service -Name 'postgresql*' -ErrorAction SilentlyContinue | Start-Service"],
            check=False)
        if wait_tcp(host, port, DB_TIMEOUT_S):
            log("db", "служба PostgreSQL запущена")
            return True

    log("db", f"НЕ УДАЛОСЬ дождаться PostgreSQL на {host}:{port}.")
    print("    Проверьте, что сервер запущен и база soundwave существует:")
    print("      docker compose up -d        # или")
    print("      createdb soundwave          # и пользователь из .env")
    return False


def gradle_command(directory: Path) -> list[str]:
    if IS_WINDOWS:
        return ["cmd", "/c", str(directory / "gradlew.bat"), "bootRun"]
    return [str(directory / "gradlew"), "bootRun"]


def start_backend(port: int) -> subprocess.Popen:
    env = os.environ.copy()
    env["SERVER_PORT"] = str(port)
    log("backend", f"запускаю REST API на порту {port} (логи ниже)")
    return subprocess.Popen(gradle_command(ROOT / "backend"),
                            cwd=ROOT / "backend", env=env)


def start_web_client(port: int, api_url: str) -> subprocess.Popen:
    env = os.environ.copy()
    env["SOUNDWAVE_API_URL"] = api_url
    # server.port в application.properties переопределяется переменной
    # окружения SERVER_PORT (стандартный relaxed binding Spring Boot)
    env["SERVER_PORT"] = str(port)
    log("web", f"запускаю веб-клиент на порту {port}, API: {api_url}")
    return subprocess.Popen(gradle_command(ROOT / "web-client"),
                            cwd=ROOT / "web-client", env=env)


def start_desktop_client(api_url: str) -> subprocess.Popen | None:
    venv_python = (ROOT / "desktop-client" / ".venv" / "Scripts" / "python.exe"
                   if IS_WINDOWS else
                   ROOT / "desktop-client" / ".venv" / "bin" / "python")
    if not venv_python.exists():
        log("desktop", f"нет виртуального окружения {venv_python};")
        log("desktop", "    создайте его и установите зависимости:")
        log("desktop", "    python -m venv .venv && pip install -r requirements.txt")
        return None
    env = os.environ.copy()
    env["SOUNDWAVE_API_URL"] = api_url
    log("desktop", f"запускаю desktop-клиент (API: {api_url})")
    return subprocess.Popen([str(venv_python), "main.py"],
                            cwd=ROOT / "desktop-client", env=env)


# ---------------------------------------------------------------- main

def main() -> int:
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass

    parser = argparse.ArgumentParser(description="Запуск SoundWave целиком")
    parser.add_argument("--backend-port", type=int, default=8080,
                        help="порт backend'а (по умолчанию 8080)")
    parser.add_argument("--web-port", type=int, default=8081,
                        help="порт веб-клиента (по умолчанию 8081)")
    parser.add_argument("--no-desktop", action="store_true",
                        help="не запускать desktop-клиент")
    parser.add_argument("--skip-db", action="store_true",
                        help="не проверять/поднимать PostgreSQL")
    args = parser.parse_args()

    env = parse_env_file()
    db_host, db_port = db_host_port(env)

    processes: list[subprocess.Popen | None] = []
    taken_ports: set[int] = set()

    # 1. База данных
    if not ensure_database(db_host, db_port, args.skip_db):
        return 1

    # 2. Backend (при занятом порту — автоподбор)
    backend_port = find_free_port(args.backend_port, taken_ports)
    backend = start_backend(backend_port)
    processes.append(backend)
    api_url = f"http://localhost:{backend_port}"
    log("backend", f"жду готовности API на {api_url}/api/v1/artists ...")
    if not wait_http(f"{api_url}/api/v1/artists", BACKEND_TIMEOUT_S, backend):
        log("backend", "НЕ запустился (см. логи выше). Частая причина: БД или миграции.")
        for proc in processes:
            kill_tree(proc)
        return 1
    log("backend", "готов")

    # 3. Веб-клиент
    web_port = find_free_port(args.web_port, taken_ports)
    web = start_web_client(web_port, api_url)
    processes.append(web)
    log("web", "жду готовности (первый запуск может собирать frontend) ...")
    if not wait_http(f"http://localhost:{web_port}/", WEB_TIMEOUT_S, web):
        log("web", "НЕ запустился (см. логи выше)")
        for proc in processes:
            kill_tree(proc)
        return 1
    log("web", f"готов: http://localhost:{web_port}")

    # 4. Desktop-клиент
    desktop = None
    if not args.no_desktop:
        desktop = start_desktop_client(api_url)
        processes.append(desktop)

    print()
    print("=" * 62)
    print("  SoundWave запущен:")
    print(f"    backend (API + Swagger): {api_url}")
    print(f"    веб-клиент:              http://localhost:{web_port}")
    if desktop is not None:
        print("    desktop-клиент:          окно приложения Flet")
    print(f"    PostgreSQL:              {db_host}:{db_port}")
    print("  Остановка всего — Ctrl+C в этом окне.")
    print("=" * 62)

    try:
        while True:
            time.sleep(3600)
    except KeyboardInterrupt:
        print()
        log("main", "останавливаю всё...")
    finally:
        for proc in processes:
            kill_tree(proc)
        log("main", "готово, процессы закрыты")
    return 0


if __name__ == "__main__":
    sys.exit(main())