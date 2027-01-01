#!/usr/bin/env python3
"""The 0.159.6 playback engine, built from pinned source for arm64 (the Shield), or for x86_64 (the emulator).

One recipe for everything: FFmpeg and its codecs, OpenSSL, the subtitle libraries, libdovi (Dolby Vision) and NOVA's
avos player with Supernova's changes. Versions and commits are in engine-supernova159.lock.json. The app only ever
carries the arm64 one; the x86_64 one is for the health check's Android TV emulator (0.160.3).
"""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import tarfile
import urllib.request
from pathlib import Path

BUILD = Path(__file__).resolve().parent
VIDEO = BUILD.parents[1]
LOCK = BUILD / "engine-supernova159.lock.json"
TARGETS = {
    "arm64-v8a": {"triple": "aarch64-linux-android", "openssl": "android-arm64", "arch": "aarch64"},
    "x86_64": {"triple": "x86_64-linux-android", "openssl": "android-x86_64", "arch": "x86_64"},
}
NDK_NAME = "android-ndk-r30-beta1"
NDK_REVISION = "Pkg.BaseRevision = 30.0.14904198"
PAGE_SIZE = "-Wl,-z,max-page-size=16384"
SUBTITLE_LIBRARIES = ["zlib", "libpng", "freetype", "fribidi", "harfbuzz", "libxml2", "fontconfig", "libunibreak",
                      "libass"]
ENGINE_FILES = {"libavos.so", "libavosjni.so", "libnvpnativehelper.so", "libavcodec.so", "libavformat.so",
                "libavutil.so", "libavfilter.so", "libswresample.so", "libswscale.so", "libdav1d.so", "libopus.so",
                "libmysofa.so"}


def require(condition, message):
    if not condition:
        raise ValueError(message)


def sha256(path):
    with Path(path).open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def git(directory, *arguments):
    return subprocess.check_output(["git", "-C", str(directory), *arguments], text=True).strip()


class Engine:
    def __init__(self, workspace, ndk, jobs, abi):
        self.abi = abi
        self.triple = TARGETS[abi]["triple"]
        self.arch = TARGETS[abi]["arch"]
        self.lock = json.loads(LOCK.read_text())
        self.work = workspace.resolve()
        self.work.mkdir(parents=True, exist_ok=True)
        self.sources = self.work / "sources"
        self.build = self.work / "build"
        self.logs = self.work / "logs"
        self.root = self.work / "root"
        self.prebuilt = self.root / "native/prebuilt"
        for folder in (self.sources, self.build, self.logs, self.prebuilt):
            folder.mkdir(parents=True, exist_ok=True)
        self.jobs = str(jobs)
        self.ndk = ndk.resolve() if ndk else self.fetch_ndk()
        require(NDK_REVISION in (self.ndk / "source.properties").read_text(), "Another NDK than the pinned one")
        self.bin = self.ndk / "toolchains/llvm/prebuilt/linux-x86_64/bin"
        # An unpacked NDK whose links became text files compiles nothing.
        require((self.bin / "clang").is_symlink(), "The NDK's links were not kept")

    # ---- fetching

    def fetch_ndk(self):
        item = self.lock["ndk"]
        folder = self.work / "toolchain"
        if not (folder / NDK_NAME).is_dir():
            archive = self.work / "ndk.zip"
            with urllib.request.urlopen(item["url"], timeout=120) as source, archive.open("wb") as target:
                shutil.copyfileobj(source, target)
            require(sha256(archive) == item["sha256"], "The NDK's download differs from the pinned one")
            subprocess.run(["unzip", "-q", str(archive), "-d", str(folder)], check=True)
            archive.unlink()
        return folder / NDK_NAME

    def checkout(self, item, destination):
        """The exact commit, and nothing else; its id is the proof that the files are the pinned ones."""
        if not (destination / ".git").exists():
            destination.mkdir(parents=True, exist_ok=True)
            subprocess.run(["git", "init", "-q", str(destination)], check=True)
        if self.head(destination) != item["commit"]:
            subprocess.run(["git", "-C", str(destination), "fetch", "-q", "--depth=1", item["repository"],
                            item["commit"]], check=True)
            subprocess.run(["git", "-C", str(destination), "checkout", "-q", "--detach", "FETCH_HEAD"], check=True)
        require(self.head(destination) == item["commit"], "Another commit than the pinned one: " + item["name"])

    @staticmethod
    def head(directory):
        result = subprocess.run(["git", "-C", str(directory), "rev-parse", "-q", "--verify", "HEAD"], text=True,
                                capture_output=True)
        return result.stdout.strip()

    def fetch(self):
        for item in self.lock["sources"]:
            self.checkout(item, self.sources / item["name"])
        for item in self.lock["modules"]:
            self.checkout(item, self.root / item["name"])

    # ---- helpers

    def compiler(self, api, plus=False):
        return str(self.bin / (self.triple + str(api) + ("-clang++" if plus else "-clang")))

    def environment(self, api=21, **extra):
        values = dict(os.environ, PATH=str(self.bin) + ":" + os.environ["PATH"], ANDROID_NDK_ROOT=str(self.ndk),
                      ANDROID_NDK_HOME=str(self.ndk), CC=self.compiler(api), CXX=self.compiler(api, True),
                      AR=str(self.bin / "llvm-ar"), RANLIB=str(self.bin / "llvm-ranlib"),
                      STRIP=str(self.bin / "llvm-strip"))
        values.update(extra)
        return values

    def run(self, name, command, folder, environment):
        log = self.logs / (name + ".log")
        with log.open("a") as out:
            out.write("COMMAND " + " ".join(map(str, command)) + "\n")
            out.flush()
            done = subprocess.run(list(map(str, command)), cwd=folder, env=environment, stdout=out,
                                  stderr=subprocess.STDOUT)
        if done.returncode:
            print("\n".join(log.read_text(errors="replace").splitlines()[-60:]), flush=True)
            raise RuntimeError(name + " did not build; see " + str(log))

    def copy_source(self, name, patches=()):
        """A copy to build in, with Supernova's patches for it."""
        copy = self.build / (name + "-source")
        if not copy.exists():
            shutil.copytree(self.sources / name, copy, symlinks=True)
            for patch in patches:
                subprocess.run(["patch", "--forward", "--batch", "-p1", "-i", str(BUILD / patch)], cwd=copy, check=True)
        return copy

    def patches(self, name):
        return [item["path"] for item in self.lock["patches"] if item["source"] == name]

    # ---- libraries

    def openssl(self):
        source = self.copy_source("openssl", self.patches("openssl"))
        folder = self.build / "openssl"
        folder.mkdir(exist_ok=True)
        prefix = self.prebuilt / "openssl" / ("dist-" + self.abi)
        # Certificates come from the device; nothing here switches their checking off.
        environment = self.environment(CFLAGS="-Os -fPIC", LDFLAGS="-Wl,-Bsymbolic," + PAGE_SIZE.removeprefix("-Wl,"))
        self.run("openssl", ["perl", source / "Configure", TARGETS[self.abi]["openssl"],
                             "-D__ANDROID_API__=21", "no-shared", "no-tests", "no-ui-console", "--prefix=" + str(prefix),
                             "--openssldir=/system/etc/security"], folder, environment)
        self.run("openssl", ["make", "-j" + self.jobs], folder, environment)
        self.run("openssl", ["make", "install_sw"], folder, environment)

    def subtitle_environment(self):
        library = "lib/" + self.abi
        folders = {name: self.prebuilt / name for name in SUBTITLE_LIBRARIES}
        configs = [str(folder / library / "pkgconfig") for folder in folders.values()]
        inner = {"freetype": "freetype2", "libpng": "libpng16", "harfbuzz": "harfbuzz", "libxml2": "libxml2"}
        includes = ["-I" + str(folders[name] / "include" / folder) for name, folder in inner.items()]
        includes += ["-I" + str(folder / "include") for folder in folders.values()]
        links = ["-L" + str(folder / library) for folder in folders.values()]
        unibreak = folders["libunibreak"]
        environment = self.environment(
            PKG_CONFIG_PATH=":".join(configs), PKG_CONFIG_LIBDIR=":".join(configs), CFLAGS="-O2 -fPIC",
            CXXFLAGS="-O2 -fPIC", CPPFLAGS=" ".join(includes), LDFLAGS=" ".join([PAGE_SIZE, *links]),
            LIBUNIBREAK_CFLAGS="-I" + str(unibreak / "include"),
            LIBUNIBREAK_LIBS="-L" + str(unibreak / library) + " -lunibreak")
        return environment, configs

    def meson_cross(self, configs):
        cross = self.build / "meson-cross.ini"
        cross.write_text(
            "[binaries]\n"
            f"c = '{self.compiler(21)}'\ncpp = '{self.compiler(21, True)}'\n"
            f"ar = '{self.bin / 'llvm-ar'}'\nstrip = '{self.bin / 'llvm-strip'}'\npkg-config = 'pkg-config'\n"
            f"[properties]\nneeds_exe_wrapper = true\npkg_config_libdir = {configs!r}\n"
            f"[host_machine]\nsystem = 'android'\ncpu_family = '{self.arch}'\ncpu = '{self.arch}'\nendian = 'little'\n"
            "[built-in options]\nc_args = ['-O2', '-fPIC']\ncpp_args = ['-O2', '-fPIC']\n"
            f"c_link_args = ['{PAGE_SIZE}']\n")
        return cross

    def meson(self, name, options, environment, configs, linking="static"):
        folder = self.build / name
        self.run(name, ["meson", "setup", folder, self.sources / name, "--cross-file", self.meson_cross(configs),
                        "--prefix=" + str(self.prebuilt / name), "--libdir=lib/" + self.abi, "--buildtype=release",
                        "--default-library=" + linking, *options], self.build, environment)
        self.run(name, ["ninja", "-C", folder, "-j" + self.jobs, "install"], self.build, environment)

    def autotools(self, name, environment, options=(), prepare=None, make=(), destination=None):
        source = self.copy_source(name)
        if name == "freetype":
            shutil.copytree(self.sources / "dlg", source / "subprojects/dlg", dirs_exist_ok=True)
        if prepare:
            self.run(name, prepare, source, dict(environment, NOCONFIGURE="1"))
        folder = self.build / name
        folder.mkdir(exist_ok=True)
        prefix = self.prebuilt / name
        prefix.mkdir(parents=True, exist_ok=True)
        flags = ["--host=" + self.triple, "--prefix=" + str(prefix), "--libdir=" + str(prefix / "lib" / self.abi),
                 "--enable-static", "--disable-shared"]
        if name == "zlib":
            flags = ["--prefix=" + str(prefix), "--libdir=" + str(prefix / "lib" / self.abi), "--static"]
        if name == "fontconfig":
            # The device's own font folders, not this machine's.
            flags = ["--host=" + self.triple, "--prefix=/usr/local", "--libdir=/usr/local/lib/" + self.abi,
                     "--enable-static", "--disable-shared"]
            for link in ("usr", "local"):
                if not (prefix / link).exists():
                    (prefix / link).symlink_to(".")
        self.run(name, [source / "configure", *flags, *options], folder, environment)
        self.run(name, ["make", "-j" + self.jobs, *make], folder, environment)
        install = dict(environment, DESTDIR=str(prefix)) if name == "fontconfig" else environment
        self.run(name, ["make", "install", *make], folder, install)

    def subtitles(self):
        environment, configs = self.subtitle_environment()
        generate = ["sh", "autogen.sh"]
        reconfigure = ["autoreconf", "-fiv", "-Wno-obsolete"]
        self.autotools("zlib", environment, make=["ARFLAGS=rc"])
        self.autotools("libpng", environment, prepare=reconfigure)
        self.autotools("freetype", environment, prepare=generate, options=[
            "--without-harfbuzz", "--with-png=yes", "--with-zlib=yes", "--without-bzip2", "--without-brotli"])
        self.meson("fribidi", ["-Dtests=false", "-Ddocs=false", "-Dbin=false"], environment, configs)
        unused = ["tests", "docs", "subset", "raster", "vector", "gpu", "utilities", "glib", "gobject", "cairo", "icu"]
        self.meson("harfbuzz", ["-Dfreetype=enabled", *["-D" + name + "=disabled" for name in unused]], environment,
                   configs)
        self.autotools("libxml2", environment, prepare=generate, options=[
            "--without-python", "--without-icu", "--without-iconv", "--with-zlib",
            "--without-xinclude", "--without-xptr", "--without-output", "--without-writer", "--without-c14n"])
        self.autotools("fontconfig", environment, prepare=reconfigure, options=[
            "--disable-docs", "--with-arch=" + self.arch, "--enable-libxml2", "ac_cv_va_copy=C99"])
        self.autotools("libunibreak", environment, prepare=generate)
        self.autotools("libass", environment, prepare=generate, options=["--enable-fontconfig", "--enable-libunibreak"])
        for name in SUBTITLE_LIBRARIES:
            require(any((self.prebuilt / name / "lib" / self.abi).glob("*.a")), "No library built for " + name)

    def codecs(self):
        environment = self.environment()
        self.meson("dav1d", ["-Denable_tools=false", "-Denable_tests=false"], environment, [], linking="shared")
        opus = self.copy_source("opus", self.patches("opus"))
        self.cmake("opus", opus, 21, ["-DOPUS_BUILD_TESTING=OFF", "-DOPUS_BUILD_PROGRAMS=OFF", "-DOPUS_DNN=OFF",
                                      "-DOPUS_PACKAGE_VERSION=" + self.lock["opus_version"]])
        zlib = self.prebuilt / "zlib"
        self.cmake("libmysofa", self.sources / "libmysofa", 23, [
            "-DBUILD_TESTS=OFF", "-DBUILD_STATIC_LIBS=OFF", "-DZLIB_INCLUDE_DIR=" + str(zlib / "include"),
            "-DZLIB_LIBRARY=" + str(zlib / "lib" / self.abi / "libz.a")])
        headers = self.prebuilt / "opus/include/opus"
        headers.mkdir(parents=True, exist_ok=True)
        for header in ("opus", "opus_defines", "opus_multistream", "opus_projection", "opus_types"):
            shutil.copyfile(opus / "include" / (header + ".h"), headers / (header + ".h"))
        headers = self.prebuilt / "libmysofa/include"
        headers.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(self.sources / "libmysofa/src/hrtf/mysofa.h", headers / "mysofa.h")
        shutil.copyfile(self.build / "libmysofa/src/mysofa_export.h", headers / "mysofa_export.h")

    def cmake(self, name, source, api, options):
        folder = self.build / name
        library = self.prebuilt / name / "lib" / self.abi
        environment = dict(os.environ)
        self.run(name, ["cmake", "-G", "Ninja", "-S", source, "-B", folder, "-DANDROID_PLATFORM=" + str(api),
                        "-DANDROID_ABI=" + self.abi, "-DANDROID_NDK=" + str(self.ndk),
                        "-DCMAKE_TOOLCHAIN_FILE=" + str(self.ndk / "build/cmake/android.toolchain.cmake"),
                        "-DCMAKE_BUILD_TYPE=Release", "-DBUILD_SHARED_LIBS=ON", "-DCMAKE_POLICY_VERSION_MINIMUM=3.5",
                        "-DCMAKE_LIBRARY_OUTPUT_DIRECTORY=" + str(library),
                        "-DCMAKE_SHARED_LINKER_FLAGS=" + PAGE_SIZE, *options], self.build, environment)
        self.run(name, ["cmake", "--build", folder, "--parallel", self.jobs], self.build, environment)

    def libdovi(self):
        """dovi_tool's library: reads Dolby Vision's per-picture data and turns profile 7 into 8.1."""
        target = self.triple.upper().replace("-", "_")
        quiet = self.triple.replace("-", "_")
        archiver = str(self.bin / "llvm-ar")
        environment = dict(os.environ)
        environment.update({
            "CARGO_TARGET_" + target + "_LINKER": self.compiler(21), "CARGO_TARGET_" + target + "_AR": archiver,
            "CC_" + quiet: self.compiler(21), "AR_" + quiet: archiver})
        staged = self.build / "libdovi-installed"
        self.run("libdovi", ["cargo", "cinstall", "--release", "--locked", "--manifest-path",
                             self.sources / "libdovi/dolby_vision/Cargo.toml", "--features", "capi", "--library-type",
                             "staticlib", "--target", self.triple, "--target-dir", self.build / "libdovi", "--prefix",
                             "/", "--libdir", "lib", "--includedir", "include", "--destdir", staged], self.build,
                 environment)
        prefix = self.prebuilt / "libdovi"
        (prefix / "lib" / self.abi).mkdir(parents=True, exist_ok=True)
        library = prefix / "lib" / self.abi / "libdovi.a"
        shutil.copyfile(staged / "lib/libdovi.a", library)
        subprocess.run([str(self.bin / "llvm-strip"), "--strip-debug", str(library)], check=True)
        shutil.copytree(staged / "include/libdovi", prefix / "include/libdovi", dirs_exist_ok=True)

    def ffmpeg(self):
        source = self.copy_source("ffmpeg", self.patches("ffmpeg"))
        tls = (source / "libavformat/tls.h").read_text()
        for key in ("tls_verify", "verify"):
            require(re.search(r'\{"' + key + r'"[^\n]+\.i64 = 1', tls), "Certificates must be checked by default")
        configs = self.build / "ffmpeg-pkgconfig"
        configs.mkdir(exist_ok=True)
        versions = {"opus": self.lock["opus_version"], "dav1d": self.version("dav1d"),
                    "libmysofa": self.version("libmysofa")}
        for name, version in versions.items():
            folder = self.prebuilt / name
            extra = " -I" + str(folder / "include/opus") if name == "opus" else ""
            (configs / (name + ".pc")).write_text(
                f"Name: {name}\nDescription: {name}\nVersion: {version}\n"
                f"Libs: -L{folder / 'lib' / self.abi} -l{name.removeprefix('lib')}\nLibs.private: -lm\n"
                f"Cflags: -I{folder / 'include'}{extra}\n")
        ssl = self.prebuilt / "openssl" / ("dist-" + self.abi)
        ssl_library = next(folder for folder in (ssl / "lib", ssl / "lib64") if (folder / "libssl.a").exists())
        links = [ssl_library, self.prebuilt / "zlib/lib" / self.abi]
        links += [self.prebuilt / name / "lib" / self.abi for name in ("dav1d", "opus", "libmysofa")]
        environment = dict(os.environ, PATH=str(self.bin) + ":" + os.environ["PATH"], PKG_CONFIG_PATH="",
                           PKG_CONFIG_LIBDIR=str(configs) + ":" + str(ssl_library / "pkgconfig"),
                           SOURCE_DATE_EPOCH="1793224800")
        prefix = self.prebuilt / "ffmpeg" / ("dist-full-" + self.abi)
        flags = [
            "--enable-cross-compile", "--target-os=android", "--arch=" + self.arch, "--cc=" + self.compiler(23),
            "--cxx=" + self.compiler(23, True), "--nm=" + str(self.bin / "llvm-nm"),
            "--ar=" + str(self.bin / "llvm-ar"), "--ranlib=" + str(self.bin / "llvm-ranlib"),
            "--strip=" + str(self.bin / "llvm-strip"), "--sysroot=" + str(self.bin.parent / "sysroot"),
            "--prefix=" + str(prefix), "--pkg-config=pkg-config", "--pkg-config-flags=--static",
            "--extra-cflags=-O2 -fPIC -I" + str(ssl / "include") + " -I" + str(self.prebuilt / "zlib/include"),
            "--extra-ldflags=" + PAGE_SIZE + ",--exclude-libs,ALL " + " ".join("-L" + str(link) for link in links),
            *self.lock["ffmpeg_options"]]
        self.run("ffmpeg", [source / "configure", *flags], source, environment)
        config = (source / "config.h").read_text()
        for licence in ("GPL", "GPLV3", "LGPLV3", "NONFREE"):
            require("#define CONFIG_" + licence + " 0" in config, "FFmpeg's licence changed: " + licence)
        self.run("ffmpeg", ["make", "-j" + self.jobs, "install"], source, environment)

    def version(self, name):
        tag = next(item["tag"] for item in self.lock["sources"] if item["name"] == name)
        return tag.removeprefix("v")

    # ---- the player

    def player(self):
        for name in ("native/libnativehelper", "FileCoreLibrary", "native/avos"):
            environment = dict(os.environ, LIBAV_CONFIG="full", BUILD="DEBUG")
            self.run(name.split("/")[-1], [self.ndk / "ndk-build", "NDK_APP_ABI=" + self.abi, "APP_PLATFORM=android-23",
                                           "LIBAV_CONFIG=full", "BUILD=DEBUG", "-j" + self.jobs], self.root / name,
                     environment)

    # ---- the package

    def package(self):
        payload = self.work / "payload"
        shutil.rmtree(payload, ignore_errors=True)
        media = payload / "libraries/MediaLib/libs" / self.abi
        files = payload / "libraries/FileCoreLibrary/libs" / self.abi
        media.mkdir(parents=True)
        files.mkdir(parents=True)
        found = list((self.root / "native/avos/libs" / self.abi).glob("*.so"))
        found += (self.root / "native/libnativehelper/libs" / self.abi).glob("*.so")
        found += (self.prebuilt / "ffmpeg" / ("dist-full-" + self.abi) / "lib").glob("*.so")
        for name in ("dav1d", "opus", "libmysofa"):
            found += (self.prebuilt / name / "lib" / self.abi).glob("*.so")
        for library in found:
            shutil.copyfile(library, media / library.name)
        for library in (self.root / "FileCoreLibrary/libs" / self.abi).glob("*.so"):
            shutil.copyfile(library, files / library.name)
        self.check_payload(media, files)
        receipt = {"schema": 1, "abi": self.abi, "source_commit": git(VIDEO, "rev-parse", "HEAD"),
                   "lock_sha256": sha256(LOCK), "sources": self.lock["sources"], "modules": self.lock["modules"],
                   "libraries": inventory(payload / "libraries")}
        (payload / "engine.json").write_text(json.dumps(receipt, indent=2) + "\n")
        delivery = self.work / "delivery"
        shutil.rmtree(delivery, ignore_errors=True)
        delivery.mkdir()
        archive = delivery / ("Supernova_0.159.6_engine_" + self.abi + ".tar.gz")
        with tarfile.open(archive, "w:gz", compresslevel=6) as packed:
            for path in sorted(payload.rglob("*")):
                if path.is_file():
                    packed.add(path, arcname=str(path.relative_to(payload)), recursive=False)
        (delivery / "archive.json").write_text(json.dumps(
            {"file": archive.name, "sha256": sha256(archive), "bytes": archive.stat().st_size,
             "source_commit": receipt["source_commit"]}, indent=2) + "\n")
        shutil.copyfile(payload / "engine.json", delivery / "engine.json")
        print((delivery / "archive.json").read_text())

    def check_payload(self, media, files):
        names = {path.name for path in media.glob("*.so")}
        require(ENGINE_FILES <= names, "Missing from the engine: " + ", ".join(sorted(ENGINE_FILES - names)))
        require(any(files.glob("*.so")), "FileCore's library is missing")
        for path in [*media.glob("*.so"), *files.glob("*.so")]:
            text = subprocess.check_output([str(self.bin / "llvm-readelf"), "-l", "-d", "--wide", str(path)], text=True)
            pages = [int(line.split()[-1], 16) for line in text.splitlines() if line.strip().startswith("LOAD ")]
            require(pages and min(pages) >= 16384, "Not aligned to 16 KB pages: " + path.name)
            needed = re.findall(r"\(NEEDED\).*?\[(.*?)\]", text)
            missing = [name for name in needed if name.startswith(("libav", "libsw", "libdav1d", "libopus", "libmy"))
                       and name not in names]
            require(not missing, path.name + " needs libraries that aren't there: " + ", ".join(missing))


def inventory(folder):
    return [{"path": str(path.relative_to(folder)), "bytes": path.stat().st_size, "sha256": sha256(path)}
            for path in sorted(folder.rglob("*")) if path.is_file()]


STEPS = ["fetch", "openssl", "subtitles", "codecs", "libdovi", "ffmpeg", "player", "package"]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--workspace", type=Path, required=True)
    parser.add_argument("--ndk", type=Path, help="An unpacked copy of the pinned NDK; fetched when left out")
    parser.add_argument("--jobs", type=int, default=4)
    parser.add_argument("--abi", choices=sorted(TARGETS), default="arm64-v8a")
    parser.add_argument("--only", choices=STEPS, nargs="*", help="Some of the steps, in the given order")
    arguments = parser.parse_args()
    engine = Engine(arguments.workspace, arguments.ndk, arguments.jobs, arguments.abi)
    for step in arguments.only or STEPS:
        print("== " + step, flush=True)
        getattr(engine, step)()


if __name__ == "__main__":
    main()
