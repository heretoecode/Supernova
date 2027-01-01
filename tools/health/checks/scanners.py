"""Check 76: deeper code scanners than lint.

SpotBugs with its security rules reads the compiled app, PMD the source. Both know hundreds of mistakes, most of them a
matter of taste; the kinds below are the ones that are usually a real fault (something may be null, a lock kept, two
threads counting at once, a log that loses its words). Each kind is one finding with every place. All else either of
them says goes to scanners.md. And every file here is read for keys and passwords that were never meant for GitHub.
"""
import collections
import json
import re
import subprocess
import xml.etree.ElementTree as xml
from pathlib import Path

import javatests
from checks import mutation

ROOT = Path(__file__).resolve().parents[3]
SCANNERS = {"spotbugs": ["com.github.spotbugs:spotbugs:4.9.8"],
            "security": ["com.h3xstream.findsecbugs:findsecbugs-plugin:1.14.0"],
            "pmd": ["net.sourceforge.pmd:pmd-cli:7.17.0", "net.sourceforge.pmd:pmd-java:7.17.0"]}
#: SpotBugs' kinds worth a finding, besides all it calls CORRECTNESS.
SPOTBUGS = {"UL_UNRELEASED_LOCK", "IS2_INCONSISTENT_SYNC", "VO_VOLATILE_INCREMENT", "LI_LAZY_INIT_UPDATE_STATIC",
            "SWL_SLEEP_WITH_LOCK_HELD", "SSD_DO_NOT_USE_INSTANCE_LOCK_ON_SHARED_STATIC_DATA",
            "NS_DANGEROUS_NON_SHORT_CIRCUIT",
            "OS_OPEN_STREAM", "OBL_UNSATISFIED_OBLIGATION", "HE_EQUALS_USE_HASHCODE", "FS_BAD_DATE_FORMAT_FLAG_COMBO",
            "ICAST_IDIV_CAST_TO_DOUBLE", "BC_IMPOSSIBLE_CAST", "DC_DOUBLECHECK", "WA_NOT_IN_LOOP",
            "SQL_INJECTION_ANDROID",
            "OBJECT_DESERIALIZATION", "REDOS", "BAD_HEXA_CONVERSION", "XXE_SAXPARSER", "XXE_DOCUMENT", "XXE_XMLREADER",
            "WEAK_TRUST_MANAGER", "WEAK_HOSTNAME_VERIFIER", "HARD_CODE_PASSWORD", "HARD_CODE_KEY", "STATIC_IV",
            "ECB_MODE",
            "ANDROID_WORLD_WRITABLE", "ANDROID_WEB_VIEW_JAVASCRIPT_INTERFACE", "PATH_TRAVERSAL_OUT", "ZIP_SLIP"}
NOT_WORTH = {"SING_SINGLETON_HAS_NONPRIVATE_CONSTRUCTOR", "RCN_REDUNDANT_NULLCHECK_WOULD_HAVE_BEEN_A_NPE"}
PMD = {"InvalidLogMessageFormat", "UselessPureMethodCall", "ImplicitSwitchFallThrough", "OverrideBothEqualsAndHashcode",
       "DontUseFloatTypeForLoopIndices", "FinalizeDoesNotCallSuperFinalize", "BrokenNullCheck", "MisplacedNullCheck",
       "JumbledIncrementer", "ReturnFromFinallyBlock", "UnusedNullCheckInEquals", "CheckSkipResult",
       "ComparisonWithNaN",
       "ClassCastExceptionWithToArray", "DoubleCheckedLocking", "UnsynchronizedStaticFormatter", "DontCallThreadRun",
       "HardCodedCryptoKey", "InsecureCryptoIv", "AvoidDecimalLiteralsInBigDecimalConstructor", "EqualsNull",
       "SuspiciousEqualsMethodName", "SuspiciousHashcodeMethodName", "SuspiciousOctalEscape",
       "UnconditionalIfStatement",
       "NonCaseLabelInSwitch", "AvoidMultipleUnaryOperators", "IdempotentOperations", "AvoidUsingOctalValues"}
RULES = ('<?xml version="1.0"?><ruleset name="faults" xmlns="http://pmd.sourceforge.net/ruleset/2.0.0">'
         '<description>Likely faults</description><rule ref="category/java/errorprone.xml"/>'
         '<rule ref="category/java/multithreading.xml"/><rule ref="category/java/security.xml"/></ruleset>')
SECRETS = {"a Google key": r"AIza[0-9A-Za-z_-]{35}",
           "a private key": r"-----BEGIN (?:RSA |EC |OPENSSH )?PRIVATE KEY-----\s+[A-Za-z0-9+/]{40}",
           "a GitHub token": r"\bgh[pousr]_[A-Za-z0-9]{36}\b|\bgithub_pat_[A-Za-z0-9_]{60,}",
           "a cloud key": r"\bAKIA[0-9A-Z]{16}\b",
           "a Slack token": r"\bxox[abprs]-[A-Za-z0-9-]{20,}", "a login in an address":
           r"\b(?:https?|smb|smbj|sftp|ftps?)://[A-Za-z0-9._-]+:(?!pass|word|secret|\*)"
           r"[^@/\s\"'<>{}$()\\]{6,}@(?!.*example)[\w.-]+\.\w+"}
#: Tests are full of logins nobody has.
MADE_UP = ("src/test/", "tools/")
READ = {".java", ".kt", ".xml", ".json", ".yml", ".yaml", ".md", ".txt", ".py", ".sh", ".gradle", ".properties",
        ".html"}


def spotbugs(file):
    """[(kind, category, place, what it says)] out of SpotBugs' own report."""
    told = []
    for one in xml.parse(file).getroot().iter("BugInstance"):
        line = one.find("SourceLine")
        if line is None:
            line = next(one.iter("SourceLine"), None)
        place = f"{line.get('sourcefile')}:{line.get('start', '?')}" if line is not None else "?"
        told.append((one.get("type"), one.get("category"), place, (one.findtext("LongMessage") or "").strip()))
    return told


def pmd(file):
    return [(one["rule"], "PMD", f"{Path(source['filename']).name}:{one['beginline']}", one["description"].strip())
            for source in json.loads(Path(file).read_text())["files"] for one in source["violations"]]


def worth(kind, category):
    return kind not in NOT_WORTH and (category == "CORRECTNESS" or kind in SPOTBUGS or kind in PMD)


def grouped(said):
    """{kind: [(place, what)]}. Pure."""
    told = collections.defaultdict(list)
    for kind, _, place, what in said:
        told[kind].append((place, what))
    return dict(sorted(told.items()))


def secrets(files):
    """[(place, what it looks like)], never the key itself. Pure. files: {name: text}."""
    found = []
    for name, text in files.items():
        for what, pattern in SECRETS.items():
            if what == "a login in an address" and name.startswith(MADE_UP):
                continue
            found += [(f"{name}:{text.count(chr(10), 0, one.start()) + 1}", what) for one in re.finditer(pattern, text)]
    return found


def scanned(report):
    """Both scanners' words on the compiled app."""
    ready = mutation.made_ready(report)
    there = (report.folder / "scanners").resolve()
    asked = (report.folder / "scanners.json").resolve()
    asked.write_text(json.dumps(SCANNERS))
    fine, said = javatests.gradle("healthScanners", "-I", str(javatests.HERE / "gradle/robot.gradle"), environment={
        "SUPERNOVA_HEALTH_IN": str(asked), "SUPERNOVA_HEALTH_OUT": str(there)}, log=report.folder / "scanners.log")
    if not fine:
        raise SystemExit(f"The scanners couldn't be had: {said[-1500:]}")
    around = ":".join(ready["compile"])
    found, rules = (report.folder / "spotbugs.xml").resolve(), (report.folder / "rules.xml").resolve()
    rules.write_text(RULES)
    subprocess.run(["java", "-Xmx5g", "-cp", f"{there}/spotbugs/*", "edu.umd.cs.findbugs.FindBugs2", "-effort:more",
                    "-medium",
                    "-xml:withMessages", "-output", str(found), "-pluginList",
                    str(next((there / "security").glob("*.jar"))),
                    "-auxclasspath", around, "-onlyAnalyze", "com.archos.-", ready["classes"]], check=True,
                    timeout=1500,
                   capture_output=True)
    other = found.with_name("pmd.json")
    # It ends with 4 when it has something to say
    subprocess.run(["java", "-cp", f"{there}/pmd/*", "net.sourceforge.pmd.cli.PmdCli", "check", "-d",
                    str(javatests.APP / "src/main/java"), "-R", str(rules), "-f", "json", "-r", str(other),
                    "--no-progress",
                    "--no-cache", "--aux-classpath", around], timeout=1500, capture_output=True)
    return spotbugs(found) + pmd(other)


def unjudged(kind, those, judged):
    """The places of one kind in files that had fewer of it when all were last looked through. Pure, for its test."""
    before = judged.get(kind, {})
    now = collections.Counter(place.split(":")[0] for place, _ in those)
    return [(place, what) for place, what in those if now[place.split(":")[0]] > before.get(place.split(":")[0], 0)]


def run(report):
    #: {kind: {file: how many}}, all looked at after 0.162.2: what was worth it is issue R452, the rest is harmless
    judged = json.loads((ROOT / "tools/health/judged_code.json").read_text())
    listed = subprocess.run(["git", "-C", str(ROOT), "ls-files", "-z"], capture_output=True, text=True,
                            check=True).stdout
    files = {name: (ROOT / name).read_text(errors="replace") for name in listed.split("\0")
             if Path(name).suffix in READ and (ROOT / name).is_file() and (ROOT / name).stat().st_size < 3_000_000}
    report.did(f"{len(files)} files read for keys")
    for place, what in secrets(files):
        report.find(place, f"this looks like {what}", area="diagnostics", serious=True,
                    key=f"secret|{place.split(':')[0]}|{what}")
    said = scanned(report)
    category = {kind: of for kind, of, _, _ in said}
    lines = ["# What the scanners say", ""]
    for kind, those in grouped(said).items():
        report.did(f"{kind}: {len(those)}")
        lines += [f"## {kind} ({category[kind]}), {len(those)}", "",
                  *(f"- {place}: {what}" for place, what in those[:60]), ""]
        those = unjudged(kind, those, judged)
        if those and worth(kind, category[kind]):
            report.find(f"The scanner's {kind}", f"{len(those)} times, such as {those[0][0]}: {those[0][1][:220]}",
                        area="engine",
                        key=f"scanner|{kind}", evidence=[f"{place}: {what}" for place, what in those[:40]])
    report.measured["what the scanners said"] = {kind: len(those) for kind, those in grouped(said).items()}
    (report.folder / "scanners.md").write_text("\n".join(lines) + "\n")


def rehearsal(folder):
    import sys
    from unittest import mock
    said = [("NP_NULL_ON_SOME_PATH", "CORRECTNESS", "A.java:3", "It may be null"),
            ("DoNotUseThreads", "PMD", "B.java:4", "No")]
    return [mock.patch.object(sys.modules[__name__], "scanned", lambda _: said)]
