"""Build and test the current UniPortal checkout against a fresh local H2 database."""

import argparse
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
from tempfile import TemporaryDirectory
import time

import requests


SUITE = Path(__file__).resolve().parent
WEBSITE = SUITE.parents[1] / "website"
REPORTS = SUITE / "reports"


def build_jar():
    maven = shutil.which("mvn")
    if not maven:
        raise RuntimeError("Cần Maven trên PATH để build UniPortal. Chạy mvn -version để kiểm tra.")
    subprocess.run([maven, "-B", "-f", str(WEBSITE / "pom.xml"), "-DskipTests", "package"],
                   cwd=WEBSITE, check=True)
    artifacts = list((WEBSITE / "target").glob("uniportal-*.jar"))
    if len(artifacts) != 1:
        raise RuntimeError("Cần đúng một tệp uniportal-*.jar trong website/target. Có thể chỉ định --jar.")
    return artifacts[0]


def wait_for_app(server, log):
    deadline = time.monotonic() + 75
    with requests.Session() as session:
        session.trust_env = False
        while server.poll() is None and time.monotonic() < deadline:
            match = re.search(r"Tomcat started on port (\d+)", log.read_text(encoding="utf-8", errors="replace"))
            if match:
                base_url = f"http://127.0.0.1:{match.group(1)}"
                try:
                    if session.get(f"{base_url}/login", timeout=1).ok:
                        return base_url
                except requests.RequestException:
                    pass
            time.sleep(0.5)
    raise RuntimeError(f"UniPortal chưa sẵn sàng. Xem log {log}")


def run(args):
    java_home = os.environ.get("JAVA_HOME")
    java_candidate = str(Path(java_home) / "bin" / "java") if java_home else "java"
    java = shutil.which(java_candidate)
    if not java:
        raise RuntimeError("Cần Java trên PATH hoặc đặt JAVA_HOME tới JDK.")
    jar = args.jar.resolve() if args.jar else build_jar()
    if not jar.is_file():
        raise RuntimeError(f"Không tìm thấy Spring Boot jar: {jar}")

    REPORTS.mkdir(exist_ok=True)
    log_path = REPORTS / "uniportal-local.log"
    with TemporaryDirectory(prefix="uniportal-lecturer-") as work, log_path.open("wb") as log:
        server = subprocess.Popen([
            java, "-Duser.timezone=Asia/Ho_Chi_Minh", "-Dfile.encoding=UTF-8",
            "-jar", str(jar), "--server.address=127.0.0.1", "--server.port=0",
            "--spring.datasource.url=jdbc:h2:mem:lecturer_test;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
            "--spring.datasource.driver-class-name=org.h2.Driver", "--spring.datasource.username=sa",
            "--spring.datasource.password=", "--spring.jpa.hibernate.ddl-auto=create",
        ], cwd=work, stdout=log, stderr=subprocess.STDOUT)
        try:
            base_url = wait_for_app(server, log_path)
            print(f"UniPortal thử nghiệm chạy tại {base_url}", flush=True)
            return subprocess.call([
                sys.executable, "-m", "pytest", str(SUITE / "tests"),
                "--junitxml", str(REPORTS / "lecturer-junit.xml"), "-v", *args.pytest_args,
            ], cwd=SUITE, env={**os.environ, "UNIPORTAL_TEST_URL": base_url})
        finally:
            if server.poll() is None:
                server.terminate()
                try:
                    server.wait(timeout=8)
                except subprocess.TimeoutExpired:
                    server.kill()
                    server.wait()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--jar", type=Path, help="Dùng một Spring Boot jar đã build từ bản UniPortal muốn kiểm thử.")
    parser.add_argument("pytest_args", nargs=argparse.REMAINDER, help="Đối số Pytest bổ sung sau dấu --.")
    args = parser.parse_args()
    if args.pytest_args[:1] == ["--"]:
        args.pytest_args = args.pytest_args[1:]
    try:
        return run(args)
    except (RuntimeError, OSError, subprocess.CalledProcessError) as error:
        print(error, file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(main())
